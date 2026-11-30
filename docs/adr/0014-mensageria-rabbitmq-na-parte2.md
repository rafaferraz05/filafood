# ADR 0014 — Mensageria assíncrona com RabbitMQ na Parte 2 (substitui a ADR 0005 em `parte2/`)

- **Status:** aceita.
- **Data:** 2026-11-29
- **Substitui:** [ADR 0005](0005-integracao-entre-contextos.md), **somente para a Parte 2** (`parte2/`).
  O monolito Vaadin continua com a integração síncrona e os eventos in-process da ADR 0005.

## Contexto

A ADR 0005 rejeitou mensageria durável porque, no monolito, não havia requisito que pagasse o custo
de mais um serviço: tudo cabia numa transação. A Parte 2 de FCCPD muda o requisito. Ela pede
serviços separados em containers, comunicação assíncrona com fila, um nó que pode cair sem perder
dados e réplicas consumindo em paralelo.

O que o sistema precisa da comunicação entre a central e os restaurantes:

1. A central aceita o pedido sem esperar a cozinha. Um restaurante lento ou fora do ar não pode
   derrubar a entrada de pedidos.
2. Um pedido aceito não se perde se o restaurante cair no meio do processamento, nem se o broker
   reiniciar.
3. Várias réplicas consomem a mesma fila, cada pedido por uma só delas por vez.
4. Uma mensagem que falha é tentada de novo algumas vezes e depois separada, sem travar as outras.
5. Dá para mostrar a fila crescendo e esvaziando durante a apresentação.

O volume é pequeno: o benchmark usa 2.000 pedidos, com 2 regiões.

## Decisão

Usar **RabbitMQ** (imagem `rabbitmq:4.1-management`) como broker, com o protocolo AMQP 0-9-1 e o
cliente `com.rabbitmq:amqp-client`, sem Spring. A topologia está em `parte2/mensageria/Topologia`,
declarada de forma idempotente pela central e pelo restaurante, então qualquer um pode subir antes:

| Fila | Tipo | Papel |
| --- | --- | --- |
| `pedidos.<regiao>` (`pedidos.centro`, `pedidos.boaviagem`) | clássica, durável | fila de trabalho da região, publicada pelo exchange padrão |
| `pedidos.<regiao>.retry` | quorum, durável, `x-message-ttl` 2000 | espera 2 s e devolve à fila principal por dead-letter (`at-least-once`) |
| `pedidos.<regiao>.dlq` | clássica, durável | recebe a mensagem depois da 3ª tentativa |

Regras de uso:

- **Publicação (central, `PublicadorRabbitMQ`):** mensagem persistente (`deliveryMode=2`),
  `mandatory=true` e **publisher confirms**. A central grava o pedido como `ENVIADO`, publica, espera
  o confirm e **só então faz commit**. Sem confirm, rollback e `503`.
- **Consumo (restaurante, `Restaurante`):** ack manual e `basicQos(1)`. O ack só sai **depois do
  commit** da transação que baixa o estoque e muda o estado do pedido.
- **Retry e DLQ (`ReencaminhadorDePedidos`):** em erro, a mensagem é republicada com confirm na fila
  `.retry` com o cabeçalho `tentativa` incrementado, e a original recebe ack. Na 3ª falha o destino é a
  `.dlq`. Duas exceções: erro de **conexão com o banco** não conta como tentativa (a mensagem volta
  para a mesma fila com `basicNack` e requeue, a cada 250 ms, e nunca vai para a DLQ por isso), e
  pedido ainda não visível no banco é reconsultado localmente até 5 vezes, a cada 50 ms, antes de ir
  para o retry.
- **Idempotência (`ConsumidorDePedidos`):** a garantia de entrega é **at-least-once**. O consumidor
  registra o `pedido_id` em `mensagem_processada` na mesma transação da baixa; uma reentrega encontra
  o registro, vira `DUPLICADO` e só recebe ack. O efeito no banco acontece uma única vez.
- **Corpo:** JSON (`MensagemDoPedido`), com o id também em `messageId`. É legível no painel do
  RabbitMQ durante a demo e não exige geração de código.

## Por que não Kafka

Kafka é um log particionado e durável. É a escolha certa para outro problema: muitos consumidores
independentes relendo o mesmo fluxo de eventos, replay, retenção longa e volume alto. Para uma fila
de trabalho de pedidos ele tem desvantagens concretas:

| Necessidade | RabbitMQ | Kafka |
| --- | --- | --- |
| Réplicas disputando a mesma fila (competing consumers) | Nativo: o broker distribui as mensagens entre os consumidores conectados. | O paralelismo é limitado ao número de partições; cada partição tem um único consumidor no grupo. |
| Confirmar uma mensagem depois do commit | Ack individual por mensagem. | Commit de offset por partição: confirmar o offset N confirma tudo antes dele. |
| Reentregar quando o consumidor cai sem ack | Automático: a mensagem volta à fila com `redelivered=true`, que é o que a demo mostra. | O consumidor relê a partir do último offset confirmado; não há a marca por mensagem. |
| Retry com espera e DLQ | Declarativo: TTL e dead-letter nas filas. | Não é nativo; exige tópicos de retry e DLQ e código para encaminhar e reprocessar. |
| Mensagem lenta ou envenenada | Afeta só a réplica que a recebeu. | Bloqueia a partição inteira até ser resolvida (head-of-line). |
| Operação no compose | Um container, painel web na porta 15672 para ver a fila crescer. | Um broker em modo KRaft com mais memória e mais configuração; o painel é ferramenta separada. |
| Volume da Parte 2 | 2.000 pedidos estão muito abaixo do limite dos dois. | O throughput maior não traz benefício neste volume. |

Mudaríamos para Kafka se o sistema passasse a usar os pedidos como fluxo de eventos para vários
consumidores (análise, fidelidade, auditoria) com replay, ou se o volume chegasse a milhares de
pedidos por segundo.

## Alternativas rejeitadas

- **Kafka:** acima.
- **gRPC síncrono com o `pedido.proto` da Parte 1:** é a evolução que a Parte 1 tinha planejado, mas
  é chamada síncrona. A central ficaria esperando o restaurante, que é justamente o acoplamento que a
  Parte 2 precisa eliminar, e um restaurante fora do ar faria o pedido falhar em vez de esperar na
  fila. O `.proto` continua na Parte 1 como registro do contrato; a Parte 2 não o usa.
- **Postgres como fila (`SELECT ... FOR UPDATE SKIP LOCKED`):** dispensaria o broker, mas não atende
  ao critério de mensageria assíncrona da disciplina e colocaria a carga de fila no mesmo banco que
  já é o ponto de contenção do estoque.
- **Redis Streams:** mais um serviço com persistência que precisaria de configuração extra (AOF) para
  não perder mensagens, sem vantagem sobre o RabbitMQ aqui.
- **Outbox transacional:** fecharia a janela em que o broker confirma e o commit da central falha.
  Adiado: a janela é estreita, e a mensagem órfã termina na DLQ sem afetar o estoque (ver
  Consequências).

## Consequências

- A central continua aceitando pedidos com os restaurantes parados; as mensagens se acumulam na fila
  e são consumidas quando eles voltam.
- **Duplicatas são esperadas**, e a idempotência no consumidor é obrigatória, não opcional. Toda
  nova operação de consumo precisa gravar `mensagem_processada` na mesma transação do efeito.
- **Não há ordem garantida** entre pedidos: com duas réplicas e o retry, um pedido posterior pode
  ser processado antes. Nenhuma regra atual depende de ordem entre pedidos diferentes.
- O status que o cliente vê é **eventual** (ver `parte2/docs/consistencia.md`): ele recebe `202` com
  `ENVIADO` e o desfecho aparece depois.
- **Janela restante sem outbox:** se o broker confirmar e o commit da central falhar, sobra uma
  mensagem de pedido que não existe no banco. O restaurante não encontra o pedido
  (`PEDIDO_NAO_VISIVEL`), a mensagem passa pelo retry e termina na DLQ. O inverso, pedido gravado
  sem mensagem, não acontece.
- **Banco fora do ar:** as mensagens voltam para a fila sem contar tentativa e são processadas
  quando o banco volta (`parte2/docs/requeue-banco.md`). Não há perda nem reprocessamento manual;
  o custo é o restaurante ficar reentregando a cada 250 ms enquanto o banco estiver fora.
- Broker e banco são instâncias únicas; a tolerância a falhas demonstrada é a dos consumidores.
- Mais um serviço para subir, monitorar e explicar. O healthcheck do compose
  (`check_port_connectivity`) e o `depends_on: service_healthy` evitam que a central ou o restaurante
  subam antes do broker.
