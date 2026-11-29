# F8 — serviços e persistência de fidelidade


## Implementado nesta etapa

- `EstadoPersistidoDaConta` conserva saldo, créditos por pedido, resgates, vínculos antigos e extrato.
  A reconstituição valida o saldo contra o extrato, débitos/devoluções e referências do histórico,
  sem executar créditos novamente. Fotografias divergentes são recusadas.
- `EstadoPersistidoDaRecompensa` restaura o catálogo sem reativar oferta excluída.
- `FidelidadeServicoAplicacao` oferece consulta da conta, catálogo ativo, resgate, cancelamento,
  vínculo/liberação, confirmação de entrega e manutenção de recompensas.
- `FidelidadeRepositorioAplicacao` é a porta; `FidelidadeJpaAdapter` implementa o armazenamento ORM.
- `V008__fidelidade.sql` cria seis tabelas: recompensa, conta, crédito, resgate, vínculo e movimentação.

O domínio é Java puro. Spring/transações ficam na aplicação; JPA, SQL e mapeadores na infraestrutura.
Os snapshots são contratos internos, não formulários nem DTOs de escrita aceitos do navegador.

## Transações e concorrência

A alteração bloqueia a conta com `PESSIMISTIC_WRITE` na transação do serviço. Para o primeiro crédito,
um `INSERT ... ON CONFLICT DO NOTHING` evita a corrida de criação da conta ausente; depois ocorre
o bloqueio. Essa pequena operação é específica do PostgreSQL, e o restante do agregado é ORM.
A conta tem `@Version`, mas o protocolo de mutação depende do lock pessimista.

No resgate, bloqueia-se primeiro a conta e depois a recompensa. A manutenção do catálogo só bloqueia
a recompensa; não inverte a ordem. Repetir o ID de resgate retorna a oferta original, mesmo após
edição/desativação/exclusão lógica do catálogo. Não é permitida exclusão física da recompensa.

O banco exige saldo não negativo, unicidade global do pedido creditado e do pedido vinculado,
unicidade de resgate por cliente e de movimento `(cliente, tipo, origem)`. O vínculo antigo permanece
quando liberado. A referência vínculo→resgate é diferida até o commit, pois as coleções ORM podem
ser gravadas em ordens diferentes. Os movimentos são acrescentados, sem reordenar/apagar o extrato.

`confirmarEntrega` faz crédito dos produtos pagos e conclusão opcional do resgate na mesma transação.
Se a conclusão for inválida, o comando falha e o crédito não deve ser persistido. Os testes locais
verificam que não se chama salvar após a falha; o teste de banco comprovará o rollback real.

Essas garantias de banco ainda dependem da aprovação dos testes de integração desta entrega.
Não há ainda consumidor RabbitMQ/outbox, deduplicação de mensagens além das chaves do domínio,
nem conexão real com eventos da F2.

## Validação

**44 testes locais aprovados:** 32 existentes do domínio + 6 de aplicação + 6 de mapeamento.
As classes de produção e os oito testes de integração também foram compilados para Java 21.
Execução direta com JDK 25, JUnit 5.11.4 e APIs Spring/JPA em cache; não é execução integral do reactor.
Os testes de aplicação usam dublês com fotografias, e os de mapeamento não abrem banco.

## Uso de IA

IA foi utlizado como um tutor para ajudar a estruturar o escope dessa funcionalidade e tirando dúvidas do processo, além de organizar esse arquivo de comilação do que foi realizado