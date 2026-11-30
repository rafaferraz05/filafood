# Modelo de consistência da Parte 2

**Resumo.** A consistência é **forte** no saldo do estoque e no estado do pedido, porque os dois
são decididos dentro do Postgres. O **status que o cliente vê** é **eventual**: a central
responde assim que o pedido entra na fila, e o desfecho chega depois, quando um restaurante
processa a mensagem.

O código fica em `parte2/persistencia` e o schema em `parte2/db/001_schema.sql`. Os testes, em
`parte2/persistencia/src/test`, rodam contra um Postgres 16 real (Testcontainers):

```powershell
.\mvnw.cmd -f parte2/pom.xml test     # precisa do Docker ligado
```

## Onde cada modelo vale

| Dado | Modelo | Quem decide | Por quê |
| --- | --- | --- | --- |
| Saldo de insumo (`estoque.saldo`) | Forte | Postgres, com UPDATE condicional e CHECK | Vender o mesmo pão duas vezes é um erro que não tem como ser corrigido depois. |
| Estado do pedido (`pedidos.estado`) | Forte | Postgres, com UPDATE condicionado ao estado de origem | Um pedido cancelado não pode ser preparado, e um pedido em preparo não pode ser cancelado. |
| Status visto pelo cliente | Eventual | A leitura acontece depois que o restaurante processa a mensagem | A central aceita pedidos mesmo com a cozinha lenta ou fora do ar. |

O Postgres é a **fonte única da verdade**. As réplicas do restaurante não guardam saldo nem
estado em memória; elas só abrem transações no banco. Por isso não há réplicas de dados para
sincronizar: o que existe são processos concorrentes disputando as mesmas linhas.

## Consistência forte no estoque

A baixa ([`BaixaDeEstoque`](../persistencia/src/main/java/br/edu/cesar/filafood/parte2/persistencia/BaixaDeEstoque.java))
é, para cada insumo:

```sql
UPDATE estoque SET saldo = saldo - :q WHERE insumo = :insumo AND saldo >= :q
```

- **Não existe a janela de ler e depois gravar.** Com um `SELECT` seguido de `UPDATE`, duas
  réplicas poderiam ler saldo 1 e as duas baixar. Aqui o teste e a escrita são um só comando.
  O Postgres trava a linha. A segunda transação espera e, no nível READ COMMITTED (o padrão),
  **reavalia o `WHERE` sobre o saldo já gravado** pela primeira. Se não sobrar saldo, o comando
  altera 0 linhas e o pedido é recusado.
- **Tudo ou nada.** Se qualquer insumo do pedido não tiver saldo, quem chama faz rollback e as
  baixas já feitas naquele pedido são desfeitas.
- **Sem deadlock.** Os insumos são baixados sempre em ordem alfabética (um `TreeMap`). Assim,
  dois pedidos Pão+Carne e Carne+Pão travam as linhas na mesma sequência.
- **O banco garante a regra por último.** `CHECK (saldo >= 0)` rejeita, com SQLSTATE `23514`,
  qualquer `UPDATE` que deixaria o saldo negativo, mesmo um que não use a baixa condicional
  (por um bug, um script manual ou outro serviço). A regra não depende do código Java.

## Consistência forte no estado do pedido

Cada transição ([`Pedidos`](../persistencia/src/main/java/br/edu/cesar/filafood/parte2/persistencia/Pedidos.java))
só acontece se o pedido ainda estiver no estado de origem:

```sql
UPDATE pedidos SET estado = 'EM_PREPARO' WHERE id = :id AND estado = 'ENVIADO'   -- iniciar preparo
UPDATE pedidos SET estado = 'CANCELADO'  WHERE id = :id AND estado = 'ENVIADO'   -- cancelar
```

Pela API, o cancelamento é o `POST /pedidos/{id}/cancelar` da central (com um `motivo`). Se o
restaurante já processou o pedido, a resposta é `409`; repetir o cancelamento responde `200` com
`jaCancelado: true`. A mensagem original continua na fila: quando o restaurante a consome, encontra
`CANCELADO`, responde `JA_ENCERRADO` e só dá ack, sem baixar nada.

```text
ENVIADO ──iniciarPreparo──► EM_PREPARO ──concluir──► CONCLUIDO
   ├──cancelar──► CANCELADO        (com motivo)
   └──recusar───► RECUSADO         (com motivo, por exemplo falta de saldo)
```

Cancelar e iniciar o preparo partem os dois de `ENVIADO`. O lock da linha serializa os dois
comandos. O que chega depois encontra o estado já mudado, altera 0 linhas e recebe `false`:
**só um vence**. O schema também barra estados inválidos e recusas ou cancelamentos sem motivo
(`CHECK`).

O consumidor do restaurante
([`ConsumidorDePedidos`](../restaurante/src/main/java/br/edu/cesar/filafood/parte2/restaurante/ConsumidorDePedidos.java))
processa cada mensagem numa **única transação**. No glossário, "em preparo" significa que a
unidade já consumiu os insumos; como o preparo é instantâneo na simulação, o pedido passa por
`EM_PREPARO` e chega a `CONCLUIDO` dentro da mesma transação, e ninguém de fora chega a ver
`EM_PREPARO` gravado:

```text
BEGIN
  SELECT estado FROM pedidos WHERE id = :id FOR UPDATE
      -- trava a linha do pedido: duas cópias da mesma mensagem (reentrega) ficam em fila aqui
      -- se o pedido ainda não está visível (a central publica antes do commit): ROLLBACK,
      --   o restaurante espera 5 x 50 ms e tenta de novo; persistindo, manda para o retry
  INSERT INTO mensagem_processada (pedido_id) ... ON CONFLICT DO NOTHING
      -- 0 linhas = mensagem já processada: resultado DUPLICADO, COMMIT e ack (nada é baixado)
  se o pedido já está CANCELADO, RECUSADO ou CONCLUIDO: resultado JA_ENCERRADO, COMMIT e ack
  SAVEPOINT antes_do_preparo
  iniciarPreparo(id)                  -- ENVIADO -> EM_PREPARO (UPDATE condicional)
  baixar(itens)                       -- UPDATE condicional por insumo, em ordem alfabética
      -- se faltar saldo: ROLLBACK TO antes_do_preparo e recusar(id, 'Estoque insuficiente.')
      --   na MESMA transação: ENVIADO -> RECUSADO, sem baixa parcial
  concluir(id)                        -- EM_PREPARO -> CONCLUIDO
COMMIT
ack da mensagem ao RabbitMQ           -- só depois do commit
```

O registro em `mensagem_processada` fica na mesma transação da baixa: ou os dois são gravados,
ou nenhum. Se o processo morrer entre o `COMMIT` e o ack, a reentrega encontra a linha e vira
`DUPLICADO`. Se o banco cair no meio, o rollback desfaz os dois e a mensagem volta para a fila
**sem contar tentativa** (requeue por indisponibilidade do banco, ver
[`requeue-banco.md`](requeue-banco.md)).

## Consistência eventual no status visto pelo cliente

O `POST /pedidos` grava o pedido como `ENVIADO`, publica a mensagem e responde **sem esperar a
cozinha**. Por isso:

- Logo depois da resposta, o cliente vê `ENVIADO`, mesmo que o pedido vá ser recusado por falta
  de saldo. O desfecho (`CONCLUIDO` ou `RECUSADO`) só aparece quando uma réplica consumir a
  mensagem; `CANCELADO` aparece assim que o `POST /pedidos/{id}/cancelar` vence a corrida. Esse atraso é o tamanho da fila mais o tempo de processamento, e cresce
  com o consumidor lento da demo.
- Se uma réplica cair entre o commit e o ack, a mensagem é entregue de novo
  (`redelivered=true`). A entrega é **at-least-once**, e a idempotência da frente B (tabela
  `mensagem_processada`, gravada na transação da baixa) faz a reentrega não baixar duas vezes.
  O efeito no banco acontece uma única vez, e o status do cliente **converge** para o mesmo
  desfecho.
- O que o cliente vê pode estar atrasado, mas nunca errado: toda leitura vem de um estado que
  foi gravado com commit, e o banco nunca mostra um saldo ou estado intermediário.

Aceitamos esse atraso porque a alternativa, a central esperar a resposta síncrona do
restaurante, faria a entrada de pedidos depender da cozinha. É justamente isso que a separação
em serviços e o broker existem para evitar.

## Alternativas descartadas

| Alternativa | Por que não |
| --- | --- |
| `SELECT` e depois `UPDATE` no Java | Abre a janela de leitura desatualizada entre réplicas; é exatamente a venda dupla. |
| `SELECT ... FOR UPDATE` no estoque | Também funciona, mas são dois comandos e um lock mais longo; o UPDATE condicional faz o mesmo em um. (O consumidor usa `FOR UPDATE` só na linha do **pedido**, para serializar cópias da mesma mensagem; o saldo continua com o UPDATE condicional.) |
| Lock otimista (`@Version` e nova tentativa) | Com 50 pedidos para saldo 10, quase todas as transações conflitariam e repetiriam. Lock otimista é bom quando conflito é raro, e aqui conflito é o caso comum. |
| Isolamento SERIALIZABLE | Aborta transações com erro de serialização e exige repetir. O UPDATE condicional já resolve a corrida em READ COMMITTED. |
| Lock distribuído (Redis etc.) | Mais um serviço que pode cair, para proteger um dado que já mora no Postgres. |
| Saldo em memória em cada réplica | Cada réplica teria o seu saldo e venderia o mesmo pão. Exigiria sincronização, ou seja, consistência eventual no estoque. |

**Custo da escolha (CAP):** no estoque escolhemos consistência em vez de disponibilidade. Se o
Postgres cair, os restaurantes param de processar. Nada se perde nesse caso: as mensagens ficam
duráveis no RabbitMQ, voltam para a fila sem contar tentativa (não vão para a DLQ por causa da
queda) e são consumidas quando o banco volta.

## Evidências

Todas vêm de `.\mvnw.cmd -f parte2/pom.xml test`, com 17 testes contra o Postgres 16.

| Conflito | Teste | Resultado |
| --- | --- | --- |
| 50 pedidos simultâneos (16 conexões) para saldo 10 | `BaixaDeEstoqueTest.cinquentaPedidosConcorrentesParaSaldoDezAprovamExatamenteDez` | Exatamente 10 aprovados e saldo final 0 |
| 400 baixas com Pão+Carne e Carne+Pão em ordem inversa | `BaixaDeEstoqueTest.pedidosComInsumosEmOrdemInversaNaoEntramEmDeadlock` | Nenhum deadlock. Sem a ordem fixa (verificado trocando o `TreeMap` por `LinkedHashMap`), o Postgres respondeu `ERROR: deadlock detected` |
| Pedido com um insumo sem saldo | `BaixaDeEstoqueTest.insumoSemSaldoRecusaOPedidoInteiroSemBaixaParcial` | Recusado e sem baixa parcial |
| `UPDATE` sem condição que deixaria saldo negativo | `SaldoNaoNegativoTest` | Rejeitado com `23514`, e a transação inteira é desfeita |
| Cancelar contra iniciar preparo, 200 corridas | `CancelamentoConcorrenteTest.emCadaCorridaExatamenteUmVence` | Um vencedor em todas: `preparo venceu 106, cancelamento venceu 94` |
| Preparo com baixa contra cancelamento, 200 corridas | `CancelamentoConcorrenteTest.preparoComBaixaContraCancelamentoNuncaConsomeInsumoDePedidoCancelado` | Só os pedidos em preparo consumiram insumo |

### Demo com o sistema distribuído

`parte2/scripts/demo-consistencia.sh` (também chamado pelo passo 5 de `scripts/demo.sh`) repete o
primeiro conflito da tabela pelo caminho real: saldo de Pão 10, 50 `POST /pedidos` simultâneos
divididos entre `pedidos.centro` e `pedidos.boaviagem`, consumidos pelas 2 réplicas, mais um pedido
duplicado pela API e uma cópia da mesma mensagem publicada direto no RabbitMQ (simula a reentrega).

```bash
cd parte2
bash scripts/demo-consistencia.sh --subir
```

Resultado da execução de 29/11 (Windows 11, Docker Desktop 4.100.1, clone limpo da `main`):

| Verificação | Resultado |
| --- | --- |
| Respostas da central | 50 × `202` e o duplicado com `200` (sem 51º pedido) |
| Desfecho | 10 `CONCLUIDO`, 40 `RECUSADO` (`Estoque insuficiente.`), saldo final 0 |
| Idempotência | 50 linhas em `mensagem_processada`; a cópia publicada no broker virou `resultado=DUPLICADO` e só recebeu ack |
| Réplicas | `restaurante-1`: 4 concluídos e 20 recusados; `restaurante-2`: 6 concluídos e 20 recusados |
| CHECK | `UPDATE` sem condição rejeitado: `violates check constraint "estoque_saldo_nao_negativo"` |

Trecho do log da cópia duplicada:

```text
restaurante-1  | [restaurante] pedido=c4-221017-02 redelivered=false
restaurante-1  | [restaurante] pedido=c4-221017-02 resultado=CONCLUIDO ACK enviado
restaurante-1  | [restaurante] pedido=c4-221017-02 redelivered=false
restaurante-1  | [restaurante] pedido=c4-221017-02 resultado=DUPLICADO ACK enviado
```
