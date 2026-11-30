# Apresentação da Parte 2: roteiro, ensaio e plano B

Cerca de 10 minutos, com todos falando. Os comandos estão em `parte2/scripts/demo.sh` (rode de
dentro de `parte2/`; no Windows, pelo Git Bash ou WSL). Os nomes de quem fala são uma sugestão a
partir das frentes do plano do dia; ajustem para que **todos os integrantes** tenham um trecho.

## Antes de apresentar

**Na véspera ou até 22h30 de hoje (29/11):**

- [ ] Ensaio cronometrado completo, com o cronômetro visível, seguindo a tabela abaixo. Anotar o
      tempo real de cada bloco e cortar fala, não demo, se passar de 10 min.
- [ ] Ensaiar as perguntas do fim deste documento: cada um responde as da própria frente sem ler.
- [ ] Gravar o **vídeo de backup** da demo inteira (`./scripts/demo.sh tudo`), com a fonte do
      terminal grande e o painel do RabbitMQ aparecendo no passo 3. Windows: Xbox Game Bar
      (`Win+Alt+R`) ou OBS. Deixar o arquivo no computador que vai apresentar **e** num link (Drive).
- [ ] Testar num clone limpo (frente A): `git clone`, `cd parte2`, `docker compose up -d --build --wait`.

**No dia, 15 minutos antes:**

- [ ] `cd parte2 && ./scripts/demo.sh preparar` (faz o `docker compose pull`, o build e sobe do zero).
      Sem internet confiável no local, rodar isso antes de sair de casa e não derrubar os volumes.
- [ ] Abrir as abas: painel do RabbitMQ em <http://localhost:15672> (filafood / filafood), já na aba
      **Queues**; o README no GitHub na seção Parte 2 (diagrama); `docs/benchmarks/fechamento.png`.
- [ ] Terminal com fonte grande (Ctrl + `+`), tema claro se o projetor for fraco, histórico limpo.
- [ ] Rodar `./scripts/demo.sh 2` uma vez para aquecer a JVM e conferir que tudo responde.
- [ ] Vídeo de backup aberto e pausado numa janela.

## Roteiro (10 min)

| Tempo | Bloco | Quem (sugestão) | O que mostrar | Comando |
| --- | --- | --- | --- | --- |
| 0:00 a 1:30 | Problema, diagrama e por que cada serviço é separado | Eloi (frente E) | Diagrama Mermaid do README; a tabela "por que separado" | — |
| 1:30 a 3:00 | Pedido de ponta a ponta ao vivo | Denys (frente A) | `202`, estado `ENVIADO` e depois `CONCLUIDO`; logs do restaurante; mesmo id de novo dá `200` | `./scripts/demo.sh 2` |
| 3:00 a 4:30 | Restaurantes parados e fila crescendo no painel | Rafael (frente B) | 300 pedidos aceitos com a cozinha parada; `pedidos.centro` com 300 prontas no painel; volta e esvazia; contagem por estado soma 300 | `./scripts/demo.sh 3` |
| 4:30 a 6:00 | Derrubar um restaurante ao vivo e mostrar a reentrega | Rafael (frente B) | Linhas `falha antes do ACK`, `redelivered=true` e `DUPLICADO`; `docker compose ps` com o restart; saldo cai exatamente 8 | `./scripts/demo.sh 4` |
| 6:00 a 7:30 | Conflito de estoque: 50 pedidos para saldo 10 | Felipe e Denys (frente C) | `CONCLUIDO 10`, `RECUSADO 40`, saldo 0; o duplicado não vira o 51º | `./scripts/demo.sh 5` |
| 7:30 a 9:00 | Paralelismo, benchmark e gargalo | Thiago (frente D) | Onde está o trecho paralelo; tabela e gráfico; por que parou em 8 threads | `./scripts/demo.sh 6` (opcional, leva alguns segundos) |
| 9:00 a 10:00 | Uso de IA (aceito e rejeitado) e limitações | Eloi (frente E) | Seção Parte 2 do `DIARIO-IA.md`; "Limitações" do README | — |

### O que dizer em cada bloco (pontos, não texto para ler)

1. **Problema e diagrama.** A Parte 1 era um processo só. Agora a central aceita pedidos sem esperar a
   cozinha; o RabbitMQ guarda o que falta processar; os restaurantes escalam com réplicas e podem
   cair; o Postgres é a fonte única da verdade do estoque; o fechamento pesado em CPU fica separado
   para não roubar processador dos consumidores.
2. **Ponta a ponta.** A central grava `ENVIADO`, publica com publisher confirm e só então dá commit.
   O cliente recebe `202` na hora; o desfecho aparece depois (consistência eventual no status).
3. **Fila crescendo.** A central continua respondendo `202` com os restaurantes parados. As
   mensagens são duráveis e persistentes: nada se perde enquanto ninguém consome.
4. **Falha.** O processo morre **depois do commit e antes do ack**, o pior momento. O broker reentrega
   (`redelivered=true`) e a tabela `mensagem_processada`, gravada na mesma transação da baixa, faz a
   reentrega virar `DUPLICADO`. Entrega at-least-once, efeito único no banco.
5. **Conflito.** `UPDATE ... WHERE saldo >= quantidade`: teste e escrita num comando só, o Postgres
   trava a linha e a segunda transação reavalia o `WHERE`. `CHECK (saldo >= 0)` como última defesa.
6. **Paralelismo.** `Fechamento.paralelo`: `ForkJoinPool` com mapas locais e merge no fim, resultado
   conferido contra o sequencial. 3,41x em 8 threads numa máquina com 8 processadores lógicos; 16
   threads não ganham mais.
7. **IA e limitações.** Um exemplo aceito e um rejeitado ou corrigido de cada frente, do diário.
   Limitações: broker e banco sem réplica, sem ordem entre pedidos, fechamento com dados em memória.

### Se algo der errado ao vivo

| Sintoma | O que fazer |
| --- | --- |
| `up` lento ou imagem não baixa | Usar o ambiente que já subiu antes; se não houver, ir direto ao vídeo de backup. |
| `connection refused` na 8088 | `docker compose ps`; se a central não estiver `healthy`, `docker compose logs central`. A porta pode estar em uso: `CENTRAL_PORTA_HOST=8090` antes do comando. |
| Passo 4 não mostra `redelivered=true` | Nenhuma réplica chegou ao 3º pedido; rodar `./scripts/demo.sh 4` de novo (os ids mudam a cada execução). |
| Qualquer passo trava mais de 30 s | Ctrl+C, dizer o que deveria aparecer e mostrar o trecho no vídeo de backup. |

## Perguntas para ensaiar

Respostas curtas, com o lugar no código para quem quiser mostrar.

**Por que RabbitMQ e não Kafka?**
Precisamos de fila de trabalho: réplicas disputando a mesma fila, ack por mensagem depois do commit,
reentrega automática e retry com DLQ. O RabbitMQ faz isso nativamente. No Kafka o paralelismo fica
limitado ao número de partições, o commit é de offset (confirma tudo antes dele), retry e DLQ precisam
ser montados à mão e uma mensagem lenta trava a partição. Kafka valeria para replay e vários
consumidores do mesmo fluxo de eventos, ou volume muito maior. Detalhes na ADR 0014.

**O que acontece se o consumidor morrer entre o commit e o ack?**
O commit já valeu: estoque baixado, pedido concluído e id gravado em `mensagem_processada`. O broker
não recebeu o ack, então quando a conexão cai ele devolve a mensagem à fila com `redelivered=true`.
Quem a recebe encontra o id já registrado, responde `DUPLICADO` e dá ack. É o passo 4 da demo
(`FalhaSimulada`, `ConsumidorDePedidos.registrarMensagem`).

**Isso é at-least-once ou exactly-once?**
A entrega é at-least-once: a mesma mensagem pode chegar mais de uma vez. O **efeito** no banco é
único, porque o consumidor é idempotente e o registro da mensagem está na mesma transação do efeito.
Não dizemos exactly-once na entrega.

**Por que o ack depois do commit, e não antes?**
Ack antes do commit é at-most-once: se o processo morrer entre os dois, a mensagem some e o pedido
fica `ENVIADO` para sempre. Depois do commit, o pior caso é uma reentrega, que a idempotência resolve.

**Por que consistência forte no estoque?**
Vender o mesmo pão duas vezes não tem conserto depois. Por isso o saldo só é decidido no Postgres,
com UPDATE condicional e CHECK. O custo, pelo CAP: se o banco cair, os restaurantes param de
processar. As mensagens não se perdem: erro de conexão com o banco não conta como tentativa, a
mensagem volta para a fila e é processada quando o banco volta (`FalhaDeConexaoBanco`).

**Onde está o gargalo?**
No fechamento, nos núcleos da CPU: o ganho para em 8 threads, que são os 8 processadores lógicos, e o
acesso à memória e a coleta de lixo pesam (hipótese, não medida com profiler). Nos consumidores, a
resposta vem do `benchmark.sh` da frente D. O que o código sugere: cada réplica processa uma mensagem
por vez por fila (`basicQos(1)`), pedidos do mesmo insumo disputam a mesma linha do estoque, e a
central espera o confirm de cada publicação.

**Por que o ganho parou em N threads?**
Porque passou do número de processadores lógicos (8 na máquina de referência). Com 16 há mais threads
que núcleos, e o escalonamento custa mais do que ganha. De 4 para 8 o ganho já é menor, porque os
núcleos extras são hyper-threading, que divide o mesmo núcleo físico.

**E se o RabbitMQ cair?**
A central responde `503` e não grava o pedido, para não existir pedido sem mensagem; o cliente tenta
de novo. O que já estava na fila é durável e persistente e volta com o broker (volume e `hostname`
fixos no compose). Os serviços reconectam sozinhos.

**Os pedidos são processados em ordem?**
Não entre pedidos diferentes: com duas réplicas e o retry, um posterior pode terminar antes. Nenhuma
regra depende dessa ordem.

**Quem escreveu o código?**
Cada um responde pela própria frente e mostra o arquivo que fez. O histórico de commits concentra a
maior parte numa conta, então todos precisam dominar o trecho que apresentam.
