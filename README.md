# FilaFood

Protótipo acadêmico de um sistema de distribuição de pedidos entre unidades de uma rede de restaurantes.

> **Avaliação da Parte 2 (FCCPD):** a versão distribuída está em [`parte2/`](parte2/). As
> instruções de execução e o relatório estão na seção [Parte 2 (FCCPD)](#parte-2-fccpd) logo abaixo.

## Parte 2 (FCCPD)

Versão distribuída do sistema da Parte 1: uma **central** recebe os pedidos por HTTP e os publica
no **RabbitMQ**, numa fila por região; duas réplicas do **restaurante** consomem as filas e baixam o
estoque no **Postgres**, que é a fonte única da verdade. Um job de **fechamento** separado faz o
trabalho pesado em CPU com paralelismo medido. Java 21 puro (`amqp-client`, JDBC, HikariCP e
Jackson), sem Spring.

### Como executar

Só precisa de Docker com Compose v2. Funciona num clone limpo, **sem `.env`**: todas as variáveis
têm valor padrão no `parte2/docker-compose.yml`.

```bash
git clone https://github.com/rafaferraz05/filafood.git
cd filafood/parte2
docker compose up -d --build --wait        # postgres, rabbitmq, central e 2 restaurantes
```

Enviar e consultar um pedido (bash, Git Bash ou WSL):

```bash
curl -i -X POST localhost:8088/pedidos -H "Content-Type: application/json" \
     -d '{"id":"p-1","cliente":"Ana","regiao":"centro","itens":[{"insumo":"Pao","quantidade":1}]}'
curl localhost:8088/pedidos/p-1             # {"id":"p-1","estado":"CONCLUIDO"} depois de processado
```

No PowerShell, use `Invoke-RestMethod` (o `curl` do Windows PowerShell é outro comando):

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8088/pedidos -ContentType 'application/json' `
  -Body '{"id":"p-1","cliente":"Ana","regiao":"centro","itens":[{"insumo":"Pao","quantidade":1}]}'
Invoke-RestMethod http://localhost:8088/pedidos/p-1
```

| Para | Comando ou endereço |
| --- | --- |
| Ver o consumo e as reentregas | `docker compose logs -f restaurante` |
| Painel do RabbitMQ (filas, mensagens prontas e sem ack) | <http://localhost:15672>, usuário `filafood`, senha `filafood` |
| Consultar o banco | `docker compose exec postgres psql -U filafood -c "SELECT * FROM estoque"` |
| Rodar o job de fechamento (paralelismo) | `docker compose run --rm fechamento` |
| Rodar os testes da Parte 2 (Postgres real via Testcontainers) | `./mvnw -f parte2/pom.xml test` na raiz (Windows: `.\mvnw.cmd`) |
| Derrubar tudo e apagar estoque e filas | `docker compose down -v` |
| Roteiro da demonstração, passo a passo | `parte2/scripts/demo.sh` e [`parte2/docs/apresentacao.md`](parte2/docs/apresentacao.md) |

Respostas do `POST /pedidos`: `202` aceito, `200` id já recebido (nada é gravado nem publicado de
novo), `400` pedido inválido, `422` região não atendida, `503` broker indisponível (o pedido não fica
gravado; o cliente tenta de novo). `GET /saude` responde `200` só quando banco e broker respondem; é o
healthcheck da central no compose.

Cancelar: `POST /pedidos/{id}/cancelar` com corpo `{"motivo":"..."}`. Responde `200` (cancelado, ou
`"jaCancelado": true` se já estava), `404` pedido inexistente e `409` se o pedido já saiu de `ENVIADO`.
Uma mensagem de pedido cancelado que ainda estava na fila é só confirmada pelo restaurante, sem baixa.

Variáveis opcionais: `CENTRAL_PORTA_HOST` (padrão 8088; a 8080 costuma estar ocupada),
`RABBITMQ_PAINEL_PORTA_HOST` (15672), `DB_PASSWORD`, `RABBITMQ_USUARIO`, `RABBITMQ_SENHA`,
`REGIOES` (`centro,boaviagem`), `FALHAR_APOS_N` (0 desliga; veja o teste de falha) e
`ATRASO_PREPARO_MS` (0 a 60000; deixa o restaurante lento para mostrar a fila crescendo, ver
[`parte2/docs/consumidor-lento.md`](parte2/docs/consumidor-lento.md)).

### Arquitetura

Os nomes abaixo são os serviços do `parte2/docker-compose.yml` e os containers que o compose cria
(projeto `filafood-parte2`).

```mermaid
flowchart LR
    cliente["cliente ou gerador de carga<br/>curl, demo.sh"]
    navegador["navegador"]

    subgraph projeto["docker compose: projeto filafood-parte2"]
        central["central<br/>filafood-parte2-central-1<br/>API HTTP, roteia por região"]

        subgraph rabbitmq["rabbitmq · filafood-parte2-rabbitmq-1"]
            filas[["pedidos.centro<br/>pedidos.boaviagem<br/>(duráveis)"]]
            retry[["pedidos.centro.retry<br/>pedidos.boaviagem.retry<br/>(quorum, TTL 2 s)"]]
            dlq[["pedidos.centro.dlq<br/>pedidos.boaviagem.dlq"]]
        end

        r1["restaurante réplica 1<br/>filafood-parte2-restaurante-1"]
        r2["restaurante réplica 2<br/>filafood-parte2-restaurante-2"]

        postgres[("postgres<br/>filafood-parte2-postgres-1<br/>estoque · pedidos ·<br/>mensagem_processada")]

        fechamento["fechamento<br/>profile fechamento, docker compose run<br/>ForkJoinPool, dados em memória (seed 42)"]
    end

    cliente -- "POST /pedidos<br/>host :8088 → 8080" --> central
    central -- "(1) grava ENVIADO" --> postgres
    central -- "(2) publica persistente<br/>e espera o confirm<br/>(3) só então commit" --> filas
    filas -- "prefetch 1<br/>ack manual" --> r1 & r2
    r1 & r2 -- "uma transação: lock do pedido,<br/>idempotência, baixa, estado" --> postgres
    r1 & r2 -. "falha, tentativa 1 ou 2" .-> retry
    retry -. "TTL expira (dead-letter)" .-> filas
    r1 & r2 -. "3ª falha" .-> dlq
    navegador -- "painel :15672" --> rabbitmq
```

Por que cada parte é um serviço separado:

| Serviço | Responsabilidade | Por que separado |
| --- | --- | --- |
| `central` | Valida o pedido, escolhe a fila da região, grava `ENVIADO` e publica | Continua aceitando pedidos mesmo com a cozinha lenta ou fora do ar; a resposta não depende do restaurante. |
| `rabbitmq` | Filas duráveis por região, retry com TTL e DLQ | Desacopla os dois lados e guarda o que ainda não foi processado. Decisão no [ADR 0014](docs/adr/0014-mensageria-rabbitmq-na-parte2.md). |
| `restaurante` (2 réplicas) | Consome as filas e aplica o pedido no banco | Escala com réplicas (consumidores concorrentes na mesma fila) e pode cair sem derrubar a entrada de pedidos. Cada réplica consome **todas** as regiões de `REGIOES`. |
| `postgres` | Estoque, estado dos pedidos e mensagens já processadas | Fonte única da verdade: as réplicas não guardam saldo em memória, então não há cópias para sincronizar. |
| `fechamento` | Explosão das fichas técnicas de 2 milhões de pedidos | Pesado em CPU; separado e sob demanda (`profiles`), não rouba processador dos consumidores no `up`. Não usa rede nem banco: gera os dados com seed fixa. |

Fluxo de um pedido, do código:

1. **Central** (`parte2/central`, `ServicoDePedidos`): abre a transação, grava o pedido como `ENVIADO`
   e publica na fila da região com `deliveryMode=2`, `mandatory=true` e **publisher confirms**
   (`PublicadorRabbitMQ`). Só faz commit depois do confirm do broker. Se a publicação falhar, faz
   rollback e responde `503`: não fica pedido `ENVIADO` sem mensagem.
2. **Restaurante** (`parte2/restaurante`, `Restaurante` e `ConsumidorDePedidos`): recebe com `prefetch 1`
   e ack manual e, **numa só transação**, trava o pedido (`SELECT ... FOR UPDATE`), registra o id em
   `mensagem_processada`, passa a `EM_PREPARO`, baixa o estoque e conclui (`CONCLUIDO`) ou, se faltar
   saldo, volta ao savepoint e recusa (`RECUSADO`). O **ack só sai depois do commit**.
3. **Erro no processamento**: a mensagem é republicada (com confirm) em `.retry` com o cabeçalho
   `tentativa`; o TTL de 2 s a devolve à fila principal. Na terceira falha ela vai para `.dlq`.
   Se a mensagem chegar antes do commit da central, o restaurante reconsulta até 5 vezes, a cada
   50 ms, e só então a manda para o retry (`EsperaPeloPedido`). Erro de conexão com o banco não conta
   como tentativa: a mensagem volta para a mesma fila (`basicNack` com requeue) e não vai para a DLQ.

### Mensageria e garantias

- **Nada se perde no broker:** filas duráveis, mensagens persistentes e publisher confirms; o volume
  `rabbitmq-dados` com `hostname` fixo mantém as mensagens quando o container é recriado.
- **At-least-once com efeito único:** a mensagem pode ser entregue mais de uma vez (queda entre o
  commit e o ack), mas a tabela `mensagem_processada` (chave `pedido_id`, gravada na mesma transação
  da baixa) faz a reentrega virar `DUPLICADO`, que só recebe ack. O estoque é baixado uma única vez.
- **Pedido duplicado na entrada:** o mesmo `id` enviado duas vezes à central esbarra na chave
  primária de `pedidos` e recebe `200` sem nova publicação.
- **Mensagem envenenada:** depois de 3 tentativas vai para a DLQ e não trava a fila.

### Consistência

Forte no saldo do estoque e no estado do pedido; eventual no status que o cliente vê. O texto
completo, com as alternativas descartadas e os testes, está em
[`parte2/docs/consistencia.md`](parte2/docs/consistencia.md). Em resumo:

- A baixa é `UPDATE estoque SET saldo = saldo - q WHERE insumo = ? AND saldo >= q`, insumos sempre em
  ordem alfabética (sem deadlock), e o schema tem `CHECK (saldo >= 0)` como última defesa
  (`parte2/persistencia/BaixaDeEstoque`, `parte2/db/001_schema.sql`).
- Cada transição de estado é um `UPDATE ... WHERE estado = <origem>`; cancelar e iniciar o preparo
  partem de `ENVIADO` e **só um vence** (`parte2/persistencia/Pedidos`).
- O cliente recebe `202` com o pedido em `ENVIADO` e vê o desfecho depois, em `GET /pedidos/{id}`.
- Evidências (Testcontainers, `./mvnw -f parte2/pom.xml test`): 50 pedidos simultâneos para saldo 10
  aprovam exatamente 10; 400 baixas em ordem inversa sem deadlock; 200 corridas de cancelar contra
  preparar com um vencedor em cada. Pela API, `POST /pedidos/{id}/cancelar` só cancela pedido em
  `ENVIADO`; se o restaurante já iniciou o preparo, a resposta é `409`.

### Paralelismo e benchmark

**Onde está o trecho paralelo:** `parte2/fechamento/Fechamento.java`, classe `Fechamento`, método
`paralelo(List<Pedido>, int threads)`. Ele cria um `ForkJoinPool` com o número de threads pedido e,
dentro dele, faz `parallelStream().collect(...)`: cada subtarefa acumula num `HashMap` local e os
mapas são somados no combinador ao final, sem estado compartilhado nem lock. O método `sequencial`
faz a mesma conta num laço, e o `main` confere que o resultado paralelo é **igual** ao sequencial em
toda repetição (lança exceção se não for).

**Tarefa:** explosão das fichas técnicas no fechamento do período, isto é, somar o consumo de cada
insumo em 2 milhões de pedidos (1 a 3 itens cada) gerados com `Random(42)`.

**Metodologia:** 3 rodadas de aquecimento da JVM, 5 repetições medidas por configuração,
`System.nanoTime()` sem contar a geração dos dados. Máquina: Intel Core i5-10210U (4 núcleos
físicos, 8 lógicos), cerca de 8 GB de RAM, Windows, JDK 21, heap máximo de 2 GB. Detalhes, CSV e
gráfico em [`docs/benchmarks/`](docs/benchmarks/README.md).

| Configuração | Tempo médio | Speedup sobre o sequencial | Speedup sobre 1 thread | Eficiência |
| --- | ---: | ---: | ---: | ---: |
| Sequencial | 442,55 ms | 1,00x | 0,79x | — |
| ForkJoinPool, 1 thread | 351,08 ms | 1,26x | 1,00x | 100% |
| 2 threads | 219,47 ms | 2,02x | 1,60x | 80% |
| 4 threads | 177,61 ms | 2,49x | 1,98x | 49% |
| 8 threads | 129,72 ms | 3,41x | 2,71x | 34% |
| 16 threads | 132,03 ms | 3,35x | 2,66x | 17% |

![Benchmark do fechamento](docs/benchmarks/fechamento.png)

**Interpretação** (análise completa em [`docs/benchmarks/README.md`](docs/benchmarks/README.md)):

- **Por que ganha:** cada pedido é independente e o acumulador é local a cada subtarefa, então o
  trabalho se divide sem lock nem contenção; o único passo serial é somar os mapas das subtarefas
  no fim, e cada um tem só uma chave por ingrediente.
- **Onde parou de crescer:** em 8 threads, que é o número de processadores lógicos da máquina. Com 16
  há o dobro de threads para os mesmos processadores, e o custo de escalonamento come o ganho
  (2,66x contra 2,71x, medido sobre 1 thread).
- **Por que não é linear:** de 4 para 8 threads os núcleos extras são hyper-threading, que divide o
  mesmo núcleo físico (o tempo cai só 1,37x). Mesmo até 4 threads a eficiência é de 49%: pela lei
  de Amdahl, equivale a cerca de 30% do tempo se comportando como serial. As causas prováveis, não
  medidas com profiler: o laço lê 2 milhões de objetos espalhados na memória (largura de banda
  compartilhada), o `merge` cria um `Long` novo a cada soma (pressão no coletor de lixo) e o turbo
  do notebook é menor com todos os núcleos ativos.
- **Qual speedup vale:** o ForkJoinPool com 1 thread foi 1,26x mais rápido que o laço sequencial
  sem nenhum paralelismo; são caminhos de código diferentes, otimizados de forma diferente pela JIT
  (numa máquina de 2 núcleos a mesma comparação deu 0,97x). Por isso o ganho atribuído ao
  paralelismo é o medido contra 1 thread: **2,71x com 8 threads**.

**Benchmark dos consumidores (frente D, pendente):** `scripts/benchmark.sh` com 1, 2 e 4
restaurantes (`docker compose up -d --scale restaurante=N`), 2.000 pedidos, 3 a 5 repetições,
throughput e latência p50, p95 e p99. Tabela a preencher com os números reais:

| Consumidores | Throughput (pedidos/s) | p50 | p95 | p99 |
| ---: | ---: | ---: | ---: | ---: |
| 1 | | | | |
| 2 | | | | |
| 4 | | | | |

Gargalos que o código permite prever e que os números devem confirmar ou descartar: cada réplica
processa uma mensagem por vez em cada fila (`basicQos(1)` e um canal por fila); todos os pedidos que
usam o mesmo insumo disputam a mesma linha de `estoque` no Postgres; e a central espera o confirm de
cada publicação, com no máximo 16 canais e 16 conexões de banco.

### Tolerância a falhas

Demonstração: um restaurante morre **depois do commit e antes do ack**, volta sozinho e a mensagem é
reentregue sem baixar o estoque duas vezes.

```bash
cd parte2
FALHAR_APOS_N=3 docker compose up -d --build --wait   # PowerShell: $env:FALHAR_APOS_N=3; docker compose up -d --build --wait
for i in $(seq 1 6); do
  curl -s -o /dev/null -X POST localhost:8088/pedidos -H "Content-Type: application/json" \
       -d "{\"id\":\"falha-$i\",\"cliente\":\"Ana\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}"
done
docker compose logs restaurante | grep -E "falha antes do ACK|redelivered=true|DUPLICADO"
docker compose ps restaurante                          # coluna STATUS mostra o restart
docker compose exec postgres psql -U filafood -c "SELECT saldo FROM estoque WHERE insumo = 'Pao'"
```

Como funciona: com `FALHAR_APOS_N=3`, cada réplica, no terceiro pedido que processar, faz o commit e
chama `Runtime.halt(17)` antes do ack (`parte2/restaurante/FalhaSimulada`). O RabbitMQ percebe a
conexão caída e devolve a mensagem sem ack à fila com `redelivered=true`; `restart: on-failure`
sobe o container de novo. A outra réplica ou a própria, ao voltar, recebe a mensagem, encontra o id
em `mensagem_processada`, responde `DUPLICADO` e dá ack. A falha acontece uma vez por container
(um arquivo marcador em `/tmp` impede que ela se repita depois do restart). O saldo de `Pao` cai
exatamente 6.

Para rodar o teste e gravar a evidência (relatório em
[`parte2/docs/teste-de-falha.md`](parte2/docs/teste-de-falha.md) e o trecho abaixo, atualizado
pelo próprio script):

```bash
bash parte2/scripts/teste-de-falha.sh
```

Trecho real de `docker compose logs --timestamps restaurante`, ordenado pelo horário, com os
pedidos que estavam sendo processados quando cada réplica caiu e os reinícios dos containers:

<!-- teste-de-falha:inicio (gerado por parte2/scripts/teste-de-falha.sh; não edite à mão) -->
```text
restaurante-1  | 2026-11-30T01:47:22.605195440Z [restaurante] Consumindo pedidos.centro
restaurante-2  | 2026-11-30T01:47:22.746332649Z [restaurante] Consumindo pedidos.centro
restaurante-1  | 2026-11-30T01:47:23.957241240Z [restaurante] pedido=falha-224650-5 redelivered=false
restaurante-1  | 2026-11-30T01:47:23.958506565Z [restaurante] pedido=falha-224650-5 ainda não visível; tentativaLocal=1/5 esperaMs=50
restaurante-1  | 2026-11-30T01:47:24.013242933Z [restaurante] pedido=falha-224650-5 commit concluído; falha antes do ACK
restaurante-2  | 2026-11-30T01:47:24.058662025Z [restaurante] pedido=falha-224650-6 redelivered=false
restaurante-2  | 2026-11-30T01:47:24.062699376Z [restaurante] pedido=falha-224650-6 commit concluído; falha antes do ACK
restaurante-1  | 2026-11-30T01:47:25.173316679Z [restaurante] Consumindo pedidos.centro
restaurante-1  | 2026-11-30T01:47:25.177042109Z [restaurante] pedido=falha-224650-5 redelivered=true
restaurante-2  | 2026-11-30T01:47:25.278499690Z [restaurante] Consumindo pedidos.centro
restaurante-2  | 2026-11-30T01:47:25.281407475Z [restaurante] pedido=falha-224650-6 redelivered=true
restaurante-1  | 2026-11-30T01:47:25.358776204Z [restaurante] pedido=falha-224650-5 resultado=DUPLICADO ACK enviado
restaurante-2  | 2026-11-30T01:47:25.437450196Z [restaurante] pedido=falha-224650-6 resultado=DUPLICADO ACK enviado

filafood-parte2-restaurante-1 RestartCount=1
filafood-parte2-restaurante-2 RestartCount=1
```
<!-- teste-de-falha:fim -->

Outras falhas cobertas pelo desenho:

| Falha | O que acontece |
| --- | --- |
| Restaurante fora do ar | A central continua respondendo `202`; as mensagens acumulam na fila (visível no painel) e são consumidas quando ele volta. |
| Broker fora do ar | A central responde `503` e não grava o pedido; o cliente reenvia. Os dois serviços reconectam sozinhos (`AutomaticRecovery`). |
| Postgres fora do ar | Os restaurantes não conseguem processar. Erro de conexão com o banco não conta como tentativa: a mensagem volta para a fila (`basicNack` com requeue, a cada 250 ms) e não vai para a DLQ, sem perda; é processada quando o banco volta ([`parte2/docs/requeue-banco.md`](parte2/docs/requeue-banco.md)). |
| Broker confirma e o commit da central falha | Sobra uma mensagem de pedido inexistente: o restaurante não o encontra no banco, ela passa pelo retry e termina na DLQ. Fechar essa janela exigiria outbox transacional (fora do escopo, ver ADR 0014). |

### Limitações

- Uma instância de cada: RabbitMQ e Postgres sem cluster nem réplica. A tolerância a falhas
  demonstrada é a dos consumidores, não a do broker ou do banco.
- Sem ordem garantida entre pedidos: com duas réplicas e o retry, um pedido posterior pode ser
  processado antes de um anterior.
- O fechamento usa dados gerados em memória, não os pedidos do Postgres.
- A API não tem autenticação.

### Uso de IA na Parte 2

Os prompts, o que foi aceito, rejeitado ou corrigido e por quê estão na seção Parte 2 do
[`DIARIO-IA.md`](DIARIO-IA.md#parte-2-fccpd).

## Documentação

| Artefato | Arquivo | Nível do DDD |
| --- | --- | --- |
| Descrição do domínio e linguagem onipresente | [`docs/dominio.md`](docs/dominio.md) | preliminar |
| Mapa da história do usuário | [`docs/historia-do-usuario.md`](docs/historia-do-usuario.md) | preliminar |
| Protótipos de alta fidelidade | `docs/prototipos/` | preliminar |
| Funcionalidades e regras de negócio | [`docs/funcionalidades.md`](docs/funcionalidades.md) | tático |
| Mapa de contextos e modelos do domínio | [`filafood.cml`](filafood.cml) | estratégico (Atendimento e integrações) e tático (F1–F6, F8–F11) |
| Guias de F1 e F2 | [Guia F1](docs/entrega/entregaf1.md) e [guia F2](docs/entrega/entregaf2.md) | operacional |
| Guia de demonstração e validação de Atendimento | [Guia F3–F5](docs/entrega/entregaf3-f5.md) e [rastreabilidade](docs/entrega/rastreabilidade-f3-f5.md) | operacional |
| Guia de demonstração de cupom e fila de preparo | [Guia F10–F11](docs/entrega/entregaf10-f11.md) e [rastreabilidade](docs/entrega/rastreabilidade-f10-f11.md) | operacional |
| Integração de fidelidade e recorrência | [F8](docs/entrega/entregaf8-integracao.md) e [F9](docs/entrega/entregaf9-integracao.md) | operacional |
| Regras de avaliação, vendas e retirada | [`docs/funcionalidades.md`](docs/funcionalidades.md) (F12–F14) | tático |
| Comparação com o modelo de referência | [`docs/entrega/comparacao-com-sgb.md`](docs/entrega/comparacao-com-sgb.md) | estrutural |
| Decisões de arquitetura (ADRs) | [`docs/adr/`](docs/adr/) | estrutural |
| Diário de uso da IA | [`DIARIO-IA.md`](DIARIO-IA.md) | — |

O mapa de contextos registra as integrações de Atendimento com Cardápio, Estoque e Entrega, e as de
Cupom (F10) e Preparo (F11) com esses contextos.
O [ADR 0008](docs/adr/0008-cml-escopo-tatico-f1-f2.md) registra a decisão inicial para F1/F2.

Convenção: o CML fica na **raiz**, como no exemplo `sgb-2025-01`. A documentação fica em `docs/`.
Os arquivos `.feature` do Cucumber ficam dentro do módulo de domínio correspondente, em
`src/test/resources`, espelhando o pacote do conceito.

Build: o `pom.xml` da raiz agrega `pai`, `parte1`, os `dominio-*` e as camadas `aplicacao`, `infraestrutura` e `apresentacao-vaadin`; `.\mvnw.cmd test` roda tudo.
Cada módulo continua rodando sozinho com `-f`, e a Parte 1 continua executável por
`java -cp parte1/target/classes`. O teste de repositório com Testcontainers roda à parte, com
`.\mvnw.cmd -pl infraestrutura -am -Pintegracao test` (exige Docker).

Aplicação: `.\mvnw.cmd -pl apresentacao-vaadin -am spring-boot:run` sobe a tela inicial em `http://localhost:8080`.
Nesta máquina as portas 8080 e 8081 são do `tailscaled`, então use
`"-Dspring-boot.run.arguments=--server.port=8090"`.

Banco do dev: copie `.env.example` para `.env` (não versionado), rode `docker compose up -d --wait db` e
exporte a mesma senha para o app (`$env:DB_PASSWORD = "..."`). O perfil `dev` é o padrão, e o schema é
aplicado pelo Flyway a partir de `infraestrutura/src/main/resources/db/migration`.


## Navegação por perfil

Abra a página inicial (`/`) e escolha como quer usar a demonstração. A barra superior mostra as
telas do perfil atual e oferece **Trocar perfil** para voltar à seleção.

| Perfil | Telas |
| --- | --- |
| Cliente | Meu pedido, Meus pedidos, Meus planos e Minha fidelidade; a avaliação é aberta pelo pedido concluído |
| Gestor da unidade | Funcionários, Insumos, Ficha técnica, Cardápio, Fornecedores, Compras, Ordens de compra, Entregadores, Zonas e taxas, Despacho e entregas, Recompensas, Cupons, Pedidos, Estações, Preparo dos produtos, Painel da cozinha, Avaliações, Painel de vendas e Relatórios de vendas |
| Atendente ou cozinheiro | Preparo do pedido, Fila de preparo e Retirada de pedidos |
| Entregador | Minhas entregas |
| Administrador da rede | Unidades e Cardápio |

O Cardápio aparece para o administrador pelo cadastro de produtos e para o gestor pelos preços
da unidade. A escolha organiza a navegação da demonstração. Os links diretos continuam abrindo
suas telas e a sessão do cliente mantém o rascunho ao trocar de perfil.

## Funcionalidades e autorias

| # | Funcionalidade | Autor | Telas principais |
| --- | --- | --- | --- |
| F1 | Controle de estoque, ficha técnica e reposição | Gabriel Rocha | `/insumos`, `/ficha-tecnica`, `/preparo` |
| F2 | Entregadores, despacho e entregas | Gabriel Rocha | `/entregadores`, `/zonas-taxas`, `/despacho`, `/minhas-entregas` |
| F3 | Gestão de unidades de atendimento | Rafael Ferraz Silva | `/unidades` |
| F4 | Pedido do cliente | Rafael Ferraz Silva | `/meu-pedido`, `/meus-pedidos` |
| F5 | Gestão de funcionários | Rafael Ferraz Silva | `/funcionarios` |
| F6 | Cardápio, preço vigente e disponibilidade | Denys | `/cardapio` |
| F7 | Compra de insumos por fornecedor | Denys | `/fornecedores`, `/compras`, `/ordens-de-compra` |
| F8 | Fidelidade: pontos e resgate | Vitor Veloso | `/fidelidade`, `/recompensas` |
| F9 | Refeições recorrentes | Vitor Veloso | `/meus-planos` |
| F10 | Pedido com cupom e cálculo do total | Abner | `/cupons`, `/meu-pedido`, `/pedidos` |
| F11 | Fila de preparo e prazo prometido | Abner | `/fila-de-preparo`, `/estacoes`, `/preparo-dos-produtos`, `/painel-da-cozinha` |
| F12 | Avaliação do pedido | Felipe | `/meus-pedidos/avaliar`, `/avaliacoes` |
| F13 | Painel de vendas e relatórios salvos | Felipe | `/painel-de-vendas`, `/relatorios-de-vendas` |
| F14 | Retirada do pedido com senha | Felipe | `/retirada` |

## Aplicação (F1 — estoque) — Gabriel Rocha

A F1 está completa: insumos (cadastro, edição, entrada, desativar/reativar), ficha técnica por
unidade, baixa por explosão da ficha ao iniciar o preparo, devolução ao cancelar e reposição. O seed
de dev traz os insumos, as fichas e o pedido #1337 dos protótipos.

| Tela | Rota |
| --- | --- |
| Início | `/` |
| Insumos | `/insumos` |
| Detalhe do insumo | `/insumos/{id}` |
| Ficha técnica | `/ficha-tecnica` |
| Preparo do pedido | `/preparo` |

- Arquitetura e camadas: [`docs/arquitetura.md`](docs/arquitetura.md).
- Como avaliar sem montar ambiente (GitHub, CI e Codespaces) e roteiro de demonstração:
  [`docs/entrega/entregaf1.md`](docs/entrega/entregaf1.md).
- Comparação com o modelo de referência `sgb-2025-01`:
[`docs/entrega/comparacao-com-sgb.md`](docs/entrega/comparacao-com-sgb.md).
- O que a F1 entrega e o que falta: [`docs/requisitos-pendentes-f1-f2.md`](docs/requisitos-pendentes-f1-f2.md).

## Aplicação (F2 — entrega) — Gabriel Rocha

A F2 está completa: cadastro de entregadores e zonas, taxa calculada pela zona e gravada no
despacho, fila de despacho, escolha do entregador elegível de menor carga, estados da entrega e
falha com nova tentativa/cancelamento. Os dados de demonstração vêm dos seeds `V905`–`V908`.

| Tela | Rota |
| --- | --- |
| Entregadores | `/entregadores` |
| Zonas e taxas | `/zonas-taxas` |
| Despacho e entregas | `/despacho` |
| Minhas entregas | `/minhas-entregas` |

- Guia end-to-end da F2: [`docs/entrega/entregaf2.md`](docs/entrega/entregaf2.md).
- Rastreabilidade: [`docs/entrega/rastreabilidade-f1-f2.md`](docs/entrega/rastreabilidade-f1-f2.md).
- Padrões: Iterator, Template Method, Strategy e Observer (ADR 0010 e ADR 0013).

Teste E2E de F1/F2 (recria o banco, sobe o app, roda Playwright e limpa):

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\e2e-f1f2.ps1
```

## Aplicação (F3 — unidades) — Rafael Ferraz Silva

O [guia end-to-end de F3–F5](docs/entrega/entregaf3-f5.md) reúne o roteiro de demonstração,
os comandos de teste e a ligação com o modelo de domínio.

No menu **Unidades** (`/unidades`), é possível buscar por nome ou região, consultar detalhes pelo
nome da unidade, cadastrar, editar, desativar, reativar, pausar e retomar. O perfil `dev` inclui
Boa Viagem e Centro como exemplos.

Para conferir a persistência, cadastre uma unidade, pause com um motivo, edite o nome e recarregue
a página. A unidade deve manter o ID, a região e o motivo da pausa. Depois retome o recebimento e
confira que o motivo desapareceu dos detalhes. O fluxo também pode ser testado com
`npm --prefix e2e test -- f3.spec.ts` após instalar as dependências do E2E e subir a aplicação.

## Aplicação (F4 — pedido do cliente) — Rafael Ferraz Silva

Em **Meu pedido** (`/meu-pedido`), informe nome e endereço, monte a composição com os produtos do
cardápio e envie. Um bairro cadastrado na rede, escrito separadamente no endereço, preenche a região
automaticamente. Por exemplo, `Rua dos Navegantes, 100, Boa Viagem`. Também é possível consultar o
bairro por CEP via ViaCEP e conferir ou preencher a região manualmente. O rascunho permanece na
sessão até ser enviado ou descartado. **Meus pedidos**
(`/meus-pedidos`) e os detalhes consultam no PostgreSQL apenas os pedidos vinculados àquela sessão.

No perfil `dev`, as unidades **Boa Viagem** e **Pina** têm regiões principais próprias e
atendem uma à região da outra. As duas oferecem **Hambúrguer Clássico**. Monte um rascunho
para Boa Viagem e pause essa unidade antes de enviar. O pedido deve ir para **Pina**.
Em **Preparo do pedido**, selecione Pina para ver a fila. O catálogo filtra pela região e
pelos itens já escolhidos. O envio revalida a disponibilidade e o preparo faz a baixa de estoque.

Em **Unidades**, o campo **Regiões adicionais** permite configurar outros bairros. Uma unidade
da região principal é sugerida primeiro. Em **Meu pedido**, o cliente escolhe uma unidade e
monta o rascunho com o catálogo dela. Para trocar de unidade, remove todos os itens. Se a unidade
escolhida não puder receber o pedido no envio, uma alternativa pode receber toda a composição.
A cobertura adicional vale para o bairro cadastrado diretamente naquela unidade.

No detalhe de um pedido enviado, use **Cancelar pedido** antes de iniciar o preparo. Para comparar,
envie outro pedido, abra-o em **Preparo do pedido** e clique em **Iniciar preparo e dar baixa**. Desde
então, o cliente acompanha o estado pelo histórico. Um pedido com quantidade superior ao saldo fica
recusado com o motivo, sem baixa. O banco serializa cancelamento e preparo pelo mesmo pedido.

A cozinha pode concluir pedidos do cliente sem coordenadas. Esses pedidos ficam **concluídos** no
histórico e aguardam a integração do endereço com o despacho. Os pedidos de demonstração que já têm
coordenadas continuam no fluxo de entrega.

## Aplicação (F5 — funcionários) — Rafael Ferraz Silva

No menu **Funcionários** (`/funcionarios`), escolha a unidade do gestor de demonstração para buscar,
consultar, cadastrar, editar, desativar e reativar funcionários. O cadastro mantém o vínculo com a
unidade selecionada. O perfil `dev` traz Ana e Bruno em Boa Viagem e Carla no Centro.

Para demonstrar o **Proxy de proteção**, deixe aberta a edição de Ana em uma aba. Abra `/funcionarios`
em outra aba do mesmo navegador e mude a unidade do gestor para Centro. Ao tentar salvar a edição na
primeira aba, o Proxy bloqueia a operação. Selecione Boa Viagem novamente para conferir o cadastro.
O fluxo também pode ser testado com `npm --prefix e2e test -- f5.spec.ts`.
O [ADR 0015](docs/adr/0015-proxy-na-gestao-de-funcionarios.md) descreve onde o Proxy entra no código.


## Aplicação (F6 — cardápio) — Denys

O administrador cadastra produtos e categorias; o gestor habilita o produto na unidade e define o preço vigente. A disponibilidade é calculada pelo saldo dos insumos da ficha técnica, e o cardápio publicado mostra somente produtos ativos, habilitados e de categorias ativas.

| Tela | Rota |
| --- | --- |
| Cardápio | `/cardapio` |

- Regras: [`docs/funcionalidades.md`](docs/funcionalidades.md#funcionalidade-6-alta).
- Testes do domínio: `.\mvnw.cmd -f dominio-cardapio/pom.xml test`.

## Aplicação (F7 — compras) — Denys

O gestor mantém fornecedores e catálogos, recebe sugestões de compra para insumos “a repor”, cria e envia ordens de compra e registra o recebimento total ou parcial. Cada recebimento gera uma entrada no estoque da F1 com o custo gravado na ordem.

| Tela | Rota |
| --- | --- |
| Fornecedores | `/fornecedores` |
| Compras | `/compras` |
| Ordens de compra | `/ordens-de-compra` |

- Regras: [`docs/funcionalidades.md`](docs/funcionalidades.md#funcionalidade-7-alta).
- Testes do domínio: `.\mvnw.cmd -f dominio-compras/pom.xml test`.

## Aplicação (F8 — fidelidade) — Vitor Veloso

O cliente acumula pontos por pedido pago e resgata recompensas; o gestor mantém o catálogo de recompensas. A integração usa a mesma sessão do cliente em Meu pedido e a confirmação da entrega para creditar pontos.

| Tela | Rota |
| --- | --- |
| Minha fidelidade | `/fidelidade` |
| Recompensas | `/recompensas` |

- Integração e demonstração: [`docs/entrega/entregaf8-integracao.md`](docs/entrega/entregaf8-integracao.md).
- Testes do domínio: `.\mvnw.cmd -f dominio-fidelidade/pom.xml test`.

## Aplicação (F9 — refeições recorrentes) — Vitor Veloso

O cliente cria planos de refeições com produtos, agenda, janela e limite; o sistema gera pedidos reais nas datas previstas, com pausa, retomada, pulo e cancelamento do plano preservando o histórico.

| Tela | Rota |
| --- | --- |
| Meus planos | `/meus-planos` |

- Integração e demonstração: [`docs/entrega/entregaf9-integracao.md`](docs/entrega/entregaf9-integracao.md).
- Testes do domínio: `.\mvnw.cmd -f dominio-recorrencia/pom.xml test`.

## Aplicação (F10 — cupom e total) — Abner

O cliente aplica um cupom no Meu pedido e vê subtotal, desconto, valor do pedido, taxa estimada e total. O gestor mantém cupons e acompanha os pedidos; o cancelamento antes da produção libera o uso do cupom.

| Tela | Rota |
| --- | --- |
| Cupons | `/cupons` |
| Meu pedido | `/meu-pedido` |
| Pedidos | `/pedidos` |

- Guia: [`docs/entrega/entregaf10-f11.md`](docs/entrega/entregaf10-f11.md).
- Testes do domínio: `.\mvnw.cmd -f dominio-cupom/pom.xml test`.

## Aplicação (F11 — fila de preparo) — Abner

O gestor configura estações e o preparo de cada produto. A cozinha vê a fila ordenada por prioridade, inicia o preparo — acionando a baixa da F1 — e marca os itens prontos; o último item conclui o pedido e o encaminha para a entrega ou retirada.

| Tela | Rota |
| --- | --- |
| Estações | `/estacoes` |
| Preparo dos produtos | `/preparo-dos-produtos` |
| Fila de preparo | `/fila-de-preparo` |
| Painel da cozinha | `/painel-da-cozinha` |

- Guia: [`docs/entrega/entregaf10-f11.md`](docs/entrega/entregaf10-f11.md).
- Testes do domínio: `.\mvnw.cmd -f dominio-preparo/pom.xml test`.

## Aplicação (F12 — avaliação) — Felipe

O cliente avalia um pedido concluído com nota de 1 a 5 e comentário opcional. O gestor consulta média, distribuição das notas e comentários da unidade, com filtro por produto e sem identificar o cliente.

| Tela | Rota |
| --- | --- |
| Avaliar pedido | `/meus-pedidos/avaliar` |
| Avaliações da unidade | `/avaliacoes` |

- Regras: [`docs/funcionalidades.md`](docs/funcionalidades.md).
- Testes do domínio: `.\mvnw.cmd -f dominio-avaliacao/pom.xml test`.

## Aplicação (F13 — painel de vendas) — Felipe

O gestor escolhe período e modalidade e vê indicadores, comparação com o período anterior, ranking de produtos e média por dia da semana. O painel pode ser salvo como relatório, listado, aberto e excluído.

| Tela | Rota |
| --- | --- |
| Painel de vendas | `/painel-de-vendas` |
| Relatórios salvos | `/relatorios-de-vendas` |

- Regras: [`docs/funcionalidades.md`](docs/funcionalidades.md).
- Testes do domínio: `.\mvnw.cmd -f dominio-vendas/pom.xml test`.

## Aplicação (F14 — retirada com senha) — Felipe

O pedido de retirada recebe uma senha sequencial por unidade e dia. Quando o preparo termina, ele entra na lista de chamada; o atendente confere a senha e entrega o produto ou remove o pedido da lista.

| Tela | Rota |
| --- | --- |
| Retirada de pedidos | `/retirada` |

- Regras: [`docs/funcionalidades.md`](docs/funcionalidades.md#funcionalidade-14-baixa).
- Testes do domínio: `.\mvnw.cmd -f dominio-retirada/pom.xml test`.

As seções abaixo descrevem a Parte 1 do trabalho — o protótipo local de concorrência em Java puro.

## Objetivo da Parte 1

Executar em um único computador uma simulação na qual vários clientes enviam pedidos ao mesmo tempo. O servidor central escolhe uma unidade que atende o endereço e encaminha o pedido para sua fila.

## Arquitetura da Parte 1

```text
Clientes simultâneos (ExecutorService)
                |
                v
        ServidorCentral
                |
        escolhe pela região
                |
       +--------+--------+
       |                 |
 Restaurante Centro  Restaurante Boa Viagem
 BlockingQueue       BlockingQueue
       |                 |
 ExecutorService     ExecutorService
       |                 |
 Estoque synchronized   Estoque synchronized
```

- `ItemPedido`: nome e quantidade de um item.
- `Pedido`: identificador, cliente, endereço e itens.
- `ServidorCentral`: seleciona uma unidade disponível que atende o endereço.
- `Restaurante`: mantém uma fila segura e trabalhadores concorrentes.
- `Estoque`: verifica e retira itens dentro de métodos `synchronized`.
- `Main`: cria os dados e simula oito pedidos chegando simultaneamente.
- `CenarioDeCarga`: cenário de carga que confere as invariantes de desfecho e falha se alguma quebrar.

## Concorrência e sincronização

Os pedidos dos clientes são enviados por um `ExecutorService` com quatro threads. Cada restaurante usa outro `ExecutorService` com duas threads para processar sua `BlockingQueue`.

O risco principal é duas threads consultarem e alterarem o mesmo estoque ao mesmo tempo. Sem sincronização, ambas poderiam enxergar a mesma quantidade e vender mais itens do que existem. O método `reservar` é `synchronized`, portanto apenas uma thread por vez executa a verificação e a retirada dos itens.

A `LinkedBlockingQueue` foi escolhida porque já é uma fila segura para uso por várias threads. Não foi criado um bloqueio manual para a fila.

Outros riscos e decisões:

- **Encerramento:** o recebimento e a mudança do estado `aberto` usam o mesmo monitor do restaurante. Assim, um pedido não pode ser aceito depois que os trabalhadores começam a encerrar. Quando o prazo de espera se esgota, `encerrar` ainda esvazia a fila com `drainTo` e registra cada pedido restante como cancelado, para que nenhum pedido aceito fique sem desfecho.
- **Contabilidade dos pedidos:** cada unidade mantém contadores atômicos de aceitos, concluídos, recusados e cancelados, e imprime o balanço ao encerrar. A invariante `aceitos = concluídos + recusados + cancelados` é verificada pelo cenário de carga.
- **Encerramento de várias unidades:** `Main` fecha as unidades em laço, com `try/catch` por unidade, e restaura o sinal de interrupção da thread principal no fim. Assim, uma interrupção ao fechar a primeira unidade não deixa a segunda aberta — o que manteria a JVM viva, já que os pools não são daemon.
- **Interrupção:** se um trabalhador for interrompido depois de reservar os itens, o pedido é cancelado e os itens são devolvidos ao estoque.
- **Erros escondidos:** o programa guarda os `Future` dos clientes e chama `get()`, permitindo que uma falha seja propagada para a thread principal.
- **Lista de restaurantes:** é preenchida antes do início dos clientes e não é alterada durante a simulação.
- **Deadlock:** o servidor central pode adquirir seu monitor e depois o monitor do restaurante ao encaminhar um pedido. Não existe o caminho inverso, do restaurante para o servidor central, portanto o fluxo atual não forma espera circular.
- **Fila sem limite:** a `LinkedBlockingQueue` atual é ilimitada. Isso é suficiente para os oito pedidos da demonstração, mas uma versão real deveria limitar a capacidade para aplicar backpressure.
- **Seleção da unidade:** nesta demonstração existe uma unidade por região. A menor fila já é considerada pelo servidor para permitir que outras unidades sejam adicionadas depois.

### Risco encontrado em teste: pedidos aceitos sem desfecho

A primeira versão do encerramento esperava até dez segundos e, esgotado esse prazo, chamava `shutdownNow()`. Os pedidos, porém, não são tarefas do executor: ficam na `BlockingQueue` da unidade. Por isso a lista devolvida por `shutdownNow()` não os recupera, e os que continuavam na fila ficavam sem consumidor — descartados sem nenhum registro, mesmo já tendo sido confirmados ao cliente.

O problema não aparece na demonstração de oito pedidos, porque a fila sempre esvazia dentro do prazo. Ele foi encontrado com um teste de carga de 120 pedidos: 120 aceitos e apenas 110 com algum desfecho registrado. A quantidade perdida varia entre execuções, porque depende do escalonamento das threads.

A correção esvazia a fila com `drainTo` depois que os trabalhadores param e registra cada pedido restante como cancelado. A drenagem é segura sem trava adicional porque, nesse ponto, `aberto` já é `false` e `receber` é `synchronized` no mesmo monitor: nenhum pedido novo consegue entrar enquanto a fila é esvaziada. Esses pedidos também não devolvem estoque, porque nunca chegaram a reservá-lo — só o pedido interrompido durante o preparo devolve.

Depois da correção, o mesmo teste registra 120 pedidos com desfecho e nenhum sem rastro. O cenário está versionado em `CenarioDeCarga.java`, então a verificação é reproduzível.

O servidor sincroniza somente a decisão rápida de roteamento. O preparo dos pedidos continua acontecendo paralelamente nos restaurantes.

## Comunicação e dados

Nesta etapa single-node, a comunicação entre o servidor central e os restaurantes acontece por chamadas de métodos Java. O arquivo `parte1/src/main/proto/pedido.proto` registra o contrato gRPC planejado para a evolução distribuída.

O método `EnviarPedido` é unário: recebe um `PedidoRequest` e devolve um `PedidoResponse`. Essa escolha é suficiente porque cada pedido gera uma única confirmação.

O `PedidoRequest` contém `pedido_id`, `cliente`, `endereco` e uma lista de itens com `nome` e `quantidade`. O `PedidoResponse` informa `recebido`, `restaurante_id` e `status`. Protobuf define os campos e tipos do contrato.

gRPC foi escolhido para a futura comunicação interna entre o servidor central e as unidades porque oferece um contrato explícito no arquivo `.proto`, geração de código e mensagens compactas. REST continuaria adequado para uma API pública acessada por navegador ou aplicativo, mas não é necessário no enlace interno desta etapa.

As dependências e o plugin do gRPC ainda não foram adicionados. Assim, esta primeira versão continua pequena e executável somente com Java.

Na Parte 2 a equipe trocou o gRPC síncrono por mensageria assíncrona com RabbitMQ, para que a central não dependa da disponibilidade da cozinha; a decisão está no [ADR 0014](docs/adr/0014-mensageria-rabbitmq-na-parte2.md).

## Como executar no Eclipse

### Simulação padrão

1. Abra `Main.java`.
2. Clique com o botão direito no arquivo.
3. Escolha **Run As > Java Application**.
4. Observe pedidos sendo processados por threads diferentes e pedidos recusados por endereço ou falta de estoque.

### Cenário de carga

Abra `CenarioDeCarga.java` e execute da mesma forma. A classe não usa biblioteca de teste: ela mesma confere as invariantes e lança `IllegalStateException` se alguma falhar. São dois cenários, ambos com duas unidades, dois trabalhadores cada e oito threads de clientes:

- 16 pedidos, que cabem no prazo de encerramento;
- 120 pedidos, que ultrapassam esse prazo e forçam a drenagem da fila.

O cenário leve passa mesmo com o defeito anterior presente, porque a fila esvazia sozinha; é o cenário pesado que impede o regresso.

## Decisões tomadas

- Aceita: Java 21 e Maven, porque Java é usado nas disciplinas e Maven permitirá adicionar gRPC depois.
- Aceita: `ExecutorService`, por controlar um conjunto pequeno de threads sem criar cada thread manualmente.
- Aceita: `LinkedBlockingQueue`, por ser uma fila pronta e segura para concorrência.
- Aceita: `synchronized` no estoque, por proteger a seção crítica com uma solução ensinada em aula.
- Rejeitada nesta etapa: Spring Boot, porque não é necessário para o protótipo local de concorrência.
- Aceita: `AtomicInteger` nos contadores de desfecho, por permitir soma segura entre threads sem abrir um bloco sincronizado apenas para isso.
- Aceita: drenar a fila em `encerrar` e registrar os pedidos restantes como cancelados, para que nenhum pedido aceito fique sem desfecho.
- Rejeitada: imprimir o log de encaminhamento antes de `fila.offer`. Numa fila com capacidade limitada, isso anunciaria "enviado" para um pedido que a fila viesse a recusar.
- Adiada: execução real de gRPC, porque primeiro será validado o comportamento single-node.

## Uso de IA nesta etapa

A IA foi usada como copiloto para organizar a estrutura Maven, propor um protótipo mínimo e revisar riscos de concorrência. A equipe deve executar o programa, estudar cada classe e registrar dúvidas ou mudanças antes da apresentação.

Os prompts, decisões aceitas ou adiadas e suas justificativas estão registrados em `DIARIO-IA.md`.

## Evidências

- [Captura da execução](evidencias/execucao-filafood.png)
- `CenarioDeCarga.java` — evidência reproduzível: qualquer pessoa executa e confere as invariantes de desfecho.
- [Diário de uso da IA](DIARIO-IA.md)

![Execução do protótipo FilaFood](evidencias/execucao-filafood.png)
