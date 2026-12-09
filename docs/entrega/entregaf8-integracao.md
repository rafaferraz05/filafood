# F8 — fidelidade integrada aos pedidos reais

Implementação preparada em 08/12/2026
Esta entrega integra F8 ao sistema com Vaadin/F1/F2/F4/F10/F11/F14. Não altera a demonstração independente em `parte2`.

## Comportamento

- `Minha fidelidade` usa o mesmo UUID de `SessaoDoCliente` usado em `Meu pedido` e `Meus pedidos`. Outra sessão tem outra conta. Isso ainda é identidade de sessão, não autenticação por senha nem recuperação de conta após perder a sessão.
- O cliente resgata na tela de fidelidade e seleciona um resgate pendente no formulário do pedido. A aplicação consulta o resgate do próprio cliente, confere o produto ativo na unidade de destino, sua ficha técnica, configuração e estação de preparo.
- O pedido deve continuar contendo ao menos um item pago no rascunho. Há uma recompensa por pedido, opcional. A oferta do resgate é uma fotografia: editar/excluir a oferta original não muda um resgate já confirmado.
- A recompensa entra como uma linha adicional de preço zero no `item_pedido`, com o sufixo `(recompensa)`. Mesmo produto comprado e resgatado mantém duas linhas, sem apagar o preço pago. O preparo/F1 considera ambas; F11 inclui ambas no prazo e na fila. A gratuidade não dispensa estoque.
- O subtotal/cupom/taxa são calculados sobre os itens pagos. A recompensa não ajuda a atingir o valor mínimo do cupom nem a faixa de isenção de taxa. Pontos usam `pedido.valor`: valor dos produtos após desconto, sem frete e sem a linha gratuita; arredondamento para baixo, um ponto por real inteiro.
- `CONCLUIDO` significa preparo terminado e não gera pontos. O evento `EntregaConcluida` da F2 credita a conta e conclui o resgate; o adaptador confirma a entrega persistida. Para F14, só a entrega efetiva da senha gera crédito, não a entrada na lista de chamada.
- Cancelamento pelo cliente/gestor, cancelamento do preparo, recusa por estoque, falha definitiva da entrega e remoção da retirada liberam o resgate para outro pedido, sem devolver os pontos. Só cancelar um resgate pendente devolve os pontos. Nova tentativa de entrega mantém o vínculo.
- Repetir a confirmação não duplica crédito. Um resgate não pode abastecer dois pedidos. Pedido sem cliente (seed antigo) não cria conta artificial.

## Arquivos e transações

`FidelidadeDoPedidoServicoAplicacao` cruza os contextos através da porta `PedidoDaFidelidadeRepositorio`. A implementação JPA lê o pedido compartilhado e adiciona a linha gratuita. O cliente não informa o valor a creditar, nem a identidade do dono do pedido para a integração.

`PedidoClienteServicoAplicacao.enviar` aceita um quarto argumento opcional, o id do resgate. O envio valida os itens pagos e a recompensa, estima a cozinha, grava o pedido/cupom/fila e vincula o resgate na mesma transação. A reserva da senha da F14 também participa: falhar no final desfaz tudo.

`FidelidadeDaEntregaListener` participa do barramento síncrono da F2. Não usa listener após commit nem nova transação: erro na fidelidade desfaz a confirmação da entrega. A remoção/entrega na F14 tem a mesma fronteira transacional. Cancelamentos da F1/F4/F10 liberam a recompensa dentro da transação original.

A conta é bloqueada com `PESSIMISTIC_WRITE`; após obter o lock, o adaptador relê a entidade para descartar uma consulta anterior à atualização por outra transação. `PESSIMISTIC_FORCE_INCREMENT`, que o Hibernate pode reportar após atualizar a entidade versionada na mesma transação, também satisfaz a exigência de bloqueio. Continuam válidos `@Version` e as restrições únicas de crédito e vínculo por pedido. Cupom é tratado antes da conta, inclusive nos cancelamentos, para manter a ordem dos bloqueios.

Não há migração nova: os registros de pedido, itens e fidelidade já comportam a integração. Não editar migrações antigas, apagar volumes ou substituir `.env`.

## Demonstração manual

1. Usar o sistema principal, normalmente na porta 8090, mantendo a mesma sessão do navegador para o cliente.
2. Montar um pedido pago e enviá-lo. `Minha fidelidade` ainda deve ter zero crédito desse pedido.
3. Preparar e concluir. Ainda não deve haver crédito. Despachar/retirar/confirmar a entrega pela F2. Voltar à fidelidade e atualizar: o extrato identifica o pedido e mostra os pontos líquidos.
4. Como gestor, cadastrar uma recompensa de produto ativo da mesma unidade, com custo menor que o saldo obtido. Como cliente, resgatar em `Minha fidelidade`.
5. Em `Meu pedido`, adicionar itens pagos e escolher o resgate em `Recompensa de fidelidade`. Enviar. Verificar a linha adicional com preço zero no detalhe, inclusive quando é o mesmo produto comprado.
6. Cancelar esse pedido antes do preparo: o resgate volta a pendente, o saldo não aumenta. Enviar outro pedido usando o mesmo resgate e completar a entrega: resgate entregue e crédito só sobre a parte paga.
7. Em outra sessão/janela anônima, verificar conta e pedidos independentes.
8. Opcional: escolher retirada na unidade. Depois do preparo, verificar que ainda não creditou. Entregar pela senha; só então atualizar a fidelidade.

O perfil antigo `f8-demo` credita uma conta artificial diferente. Ele não abastece a conta da sessão atual; para esta demonstração, obtenha pontos com uma entrega real.

## Validação automatizada

`F8PedidosReaisIT` inicia o contexto real de serviços Spring, usa Flyway e PostgreSQL em schema exclusivo e exercita envio, estoque, entrega, cancelamento, retirada, isolamento de clientes, rollback e concorrência. O frontend não é iniciado nesse teste. `SessaoDoClienteTest` verifica o compartilhamento da identidade entre pedidos e fidelidade. `FidelidadePersistenciaIT` inclui regressão de consulta anterior ao lock.

Execute na raiz do repositório:

```powershell
.\mvnw.cmd test
```

Os testes de banco exigem um banco PostgreSQL de teste acessível e um usuário com permissão para criar schema. Configure `F8_TEST_JDBC_URL`, `F8_TEST_DB_USER` e `F8_TEST_DB_PASSWORD` apenas no seu terminal. O teste cria e remove exclusivamente seu schema `f8_real_<uuid>` (e `teste_f8_<uuid>` no teste de persistência).

```powershell
.\mvnw.cmd -pl apresentacao-vaadin -am test "-Dtest=F8PedidosReaisIT,SessaoDoClienteTest,FidelidadePersistenciaIT" "-Dsurefire.failIfNoSpecifiedTests=false"
```

## Uso de IA

IA foi utlizado como um tutor para ajudar a estruturar o escope dessa funcionalidade e tirando dúvidas do processo, além de organizar esse arquivo de comilação do que foi realizado