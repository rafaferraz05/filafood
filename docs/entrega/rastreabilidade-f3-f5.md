# Rastreabilidade — F3, F4 e F5

Os IDs vêm do [mapa de histórias](../historia-do-usuario.md#9-mapas-das-funcionalidades-de-rafael).
As tags identificam os cenários Cucumber das [regras de negócio](../funcionalidades.md).
Use o [guia de demonstração](entregaf3-f5.md) para executar os fluxos.

## F3 — Unidades

| História | Regra | Cenário Cucumber | Código | Tela |
| --- | --- | --- | --- | --- |
| UN-01 | RN 1 — Nome e edição | [`@f3-rn1`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/unidade/unidade.feature) | [Unidade.editar](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Unidade.java), [UnidadeServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/unidade/UnidadeServicoAplicacao.java) | `/unidades` |
| UN-02 | RN 2 — Região de atendimento | [`@f3-rn2`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/unidade/unidade.feature) | [Unidade.editar](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Unidade.java) | `/unidades` |
| UN-03 | RN 3 — Telefone opcional | [`@f3-rn3`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/unidade/unidade.feature) | [Dados.telefone](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Dados.java) | `/unidades` |
| UN-04 | RN 4 — Disponibilidade, pausa e retomada | [`@f3-rn4`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/unidade/unidade.feature) | [Unidade](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Unidade.java), [UnidadeRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/atendimento/UnidadeRepositorioJpa.java) | `/unidades` → envio em `/meu-pedido` |

## F4 — Pedido do cliente

| História | Regra | Cenário Cucumber | Código | Tela |
| --- | --- | --- | --- | --- |
| PE-01 | RN 1 — Dados e envio | [`@f4-rn1`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/pedido/pedido.feature) | [Pedido.validarParaEnvio](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Pedido.java), [RegiaoDeEntregaServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/pedido/RegiaoDeEntregaServicoAplicacao.java) | `/meu-pedido` |
| PE-02 | RN 2 — Adicionar, somar, alterar e remover itens | [`@f4-rn2`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/pedido/pedido.feature) | [Pedido](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Pedido.java), [ItemDoPedido](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/ItemDoPedido.java) | `/meu-pedido` |
| PE-03 | RN 3 — Edição e descarte do rascunho | [`@f4-rn3`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/pedido/pedido.feature) | [PedidosDoCliente](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/PedidosDoCliente.java), [SessaoDoCliente](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/atendimento/pedido/SessaoDoCliente.java) | `/meu-pedido` |
| PE-04 | RN 4 — Seleção de unidade ou recusa | [`@f4-rn4`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/pedido/pedido.feature) | [PedidoClienteServicoAplicacao.enviar](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/pedido/PedidoClienteServicoAplicacao.java), [UnidadeRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/atendimento/UnidadeRepositorioJpa.java) | `/meu-pedido` → detalhe |
| PE-05 | RN 5 — Histórico, estados e motivo da recusa | [`@f4-rn5`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/pedido/pedido.feature) | [PedidoDoClienteRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/PedidoDoClienteRepositorioJpa.java), [BaixaDoPreparoServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/estoque/movimentacao/BaixaDoPreparoServicoAplicacao.java) | `/meus-pedidos`, `/meus-pedidos/pedido/{id}` |
| PE-06 | RN 6 — Cancelamento antes do preparo | [`@f4-rn6`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/pedido/pedido.feature) | [PedidoClienteServicoAplicacao.cancelar](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/pedido/PedidoClienteServicoAplicacao.java), [PedidoJpaRepository](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/PedidoJpaRepository.java) | `/meus-pedidos/pedido/{id}`, `/preparo` |

## F5 — Funcionários

| História | Regra | Cenário Cucumber | Código | Tela |
| --- | --- | --- | --- | --- |
| FU-01 | RN 1 — Nome e identificação na unidade | [`@f5-rn1`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/funcionario/funcionario.feature) | [Funcionario.editar](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Funcionario.java), [FuncionarioProxy](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/funcionario/FuncionarioProxy.java) | `/funcionarios` |
| FU-02 | RN 2 — Função na unidade | [`@f5-rn2`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/funcionario/funcionario.feature) | [Funcionario.editar](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Funcionario.java) | `/funcionarios` |
| FU-03 | RN 3 — Telefone opcional | [`@f5-rn3`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/funcionario/funcionario.feature) | [Dados.telefone](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Dados.java) | `/funcionarios` |
| FU-04 | RN 4 — Desativação e reativação | [`@f5-rn4`](../../dominio-atendimento/src/test/resources/br/edu/cesar/filafood/dominio/atendimento/funcionario/funcionario.feature) | [FuncionarioServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/funcionario/FuncionarioServicoAplicacao.java), [Funcionario](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento/Funcionario.java) | `/funcionarios` |

## Verificações operacionais

| O que verificar | Prova |
| --- | --- |
| Unidade continua pausada após edição e recarga, pode ser retomada e altera a aceitação de novos pedidos | [F3 no navegador](../../e2e/tests/f3.spec.ts) e [F4 no navegador](../../e2e/tests/f4.spec.ts) |
| Atendimento grava itens e restringe histórico, detalhe e cancelamento ao dono do pedido | [AtendimentoPostgresIT](../../infraestrutura/src/test/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/AtendimentoPostgresIT.java) e [F4 no navegador](../../e2e/tests/f4.spec.ts) |
| Preparo e cancelamento disputam o mesmo pedido. Falta de saldo aparece no histórico com os saldos preservados | [AtendimentoPostgresIT](../../infraestrutura/src/test/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/AtendimentoPostgresIT.java) e [F4 no navegador](../../e2e/tests/f4.spec.ts) |
| Proxy barra edição de funcionário quando o gestor troca para outra unidade em uma segunda aba | [F5 no navegador](../../e2e/tests/f5.spec.ts) |
