# F10–F11 — Guia de demonstração de cupom e fila de preparo

Esta é a entrega de Abner para Pedido com cupom de desconto e cálculo do total (F10, alta) e Fila de
preparo na cozinha e prazo prometido (F11, alta). A [rastreabilidade](rastreabilidade-f10-f11.md) liga
cada história à regra, ao Cucumber, ao código e à tela. As regras estão em
[funcionalidades.md](../funcionalidades.md#funcionalidade-10-alta) e os protótipos em
[CUPOM-E-PREPARO.md](../prototipos/CUPOM-E-PREPARO.md).

## 1. Os quatro níveis do DDD

| Nível | Onde conferir |
| --- | --- |
| Preliminar | [Vocabulário do domínio](../dominio.md), [histórias CU e CZ](../historia-do-usuario.md#121-catálogo-da-funcionalidade-10) e [protótipos de cupom e preparo](../prototipos/CUPOM-E-PREPARO.md) |
| Estratégico | `ContextMap IntegracoesDeAtendimento` em [filafood.cml](../../filafood.cml), com os contextos Cupom e Preparo ligados a Atendimento, Cardápio, Estoque e Entrega |
| Tático | Agregados `Cupom`, `UsoDoCupom`, `EstacaoDePreparo`, `ConfiguracaoDePreparo`, `PedidoNaCozinha` e `AlertaDeAtraso` no CML, em [dominio-cupom](../../dominio-cupom/src/main/java/br/edu/cesar/filafood/dominio/cupom) e em [dominio-preparo](../../dominio-preparo/src/main/java/br/edu/cesar/filafood/dominio/preparo). As tags `@f10-rn1` a `@f11-rn6` identificam os cenários |
| Operacional | Rotas Vaadin, serviços de aplicação, adaptadores JPA, migrações Flyway e testes em PostgreSQL e no navegador |

Os dois domínios não dependem de outros módulos de domínio. O que vem de fora entra por id ou por
uma porta pequena: o preço e a ficha técnica chegam como `ProdutoParaVenda`, a taxa como
`TaxaEstimada` e a baixa do estoque como `BaixaDoEstoque`. Quem cruza os contextos é a camada de
aplicação.

## 2. Da tela ao banco

| Funcionalidade | Fluxo | Persistência |
| --- | --- | --- |
| F10 · Cupons | [CuponsRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/cupom/CuponsRota.java) → [CupomServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/cupom/CupomServicoAplicacao.java) → `CupomServico` e `Cupom` → [CupomRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/cupom/CupomRepositorioJpa.java) | [V017](../../infraestrutura/src/main/resources/db/migration/V017__cupom.sql) cria `cupom`, `cupom_unidade` e `uso_cupom`, com código único e um uso por pedido. |
| F10 · Envio | [MeuPedidoRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/atendimento/pedido/MeuPedidoRota.java) → [PedidoClienteServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/pedido/PedidoClienteServicoAplicacao.java) (F4) → [PedidoComCupomServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/cupom/PedidoComCupomServicoAplicacao.java) → `MontagemDoPedido`, `AplicacaoDoCupom`, `CalculoDoTotal` e `RecebimentoNaCozinha` → [PedidoComCupomRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/PedidoComCupomRepositorioJpa.java) | [V018](../../infraestrutura/src/main/resources/db/migration/V018__pedido_com_cupom.sql) acrescenta modalidade, valores, cupom e preço dos itens ao `pedido` e cria `pedido_transicao`. |
| F10 · Pedidos | [PedidosDaUnidadeRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/cupom/PedidosDaUnidadeRota.java) e [DetalheDoPedidoRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/cupom/DetalheDoPedidoRota.java) → [PedidosDaUnidadeServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/cupom/PedidosDaUnidadeServicoAplicacao.java) → `CancelamentoDoPedido` | O cancelamento grava a transição com o motivo e libera o uso do cupom. |
| F11 · Estações e produtos | [EstacoesRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/preparo/EstacoesRota.java) e [PreparoDosProdutosRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/preparo/PreparoDosProdutosRota.java) → [EstacaoServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/preparo/EstacaoServicoAplicacao.java) e [ConfiguracaoServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/preparo/ConfiguracaoServicoAplicacao.java) → [EstacaoRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/preparo/EstacaoRepositorioJpa.java) | [V019](../../infraestrutura/src/main/resources/db/migration/V019__estacao_preparo.sql) cria `estacao_preparo`, com nome único na unidade, e `configuracao_preparo`. |
| F11 · Fila e painel | [FilaDePreparoRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/preparo/FilaDePreparoRota.java) e [PainelDaCozinhaRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/preparo/PainelDaCozinhaRota.java) → [FilaDePreparoServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/preparo/FilaDePreparoServicoAplicacao.java) e [PainelDoGestorServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/preparo/PainelDoGestorServicoAplicacao.java) → `OrdemDaFila`, `PedidoNaCozinha` e `VigilanciaDeAtraso` → [PedidoNaCozinhaRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/preparo/PedidoNaCozinhaRepositorioJpa.java) | [V020](../../infraestrutura/src/main/resources/db/migration/V020__fila_de_preparo.sql) acrescenta o prazo prometido e cria `item_preparo` e `alerta_atraso`, com um alerta por pedido. |

No perfil `dev`, os seeds [V913](../../infraestrutura/src/main/resources/db/seed/V913__seed_cupons.sql) a
[V916](../../infraestrutura/src/main/resources/db/seed/V916__seed_fila_de_preparo.sql) carregam os cupons
dos protótipos, as estações das três unidades, a configuração de preparo de todos os produtos menos a
Batata Rústica, as zonas de Centro e Pina e a fila dos pedidos de demonstração.

### Como as funcionalidades se ligam

O [ADR 0016](../adr/0016-integracao-f10-f11-no-pedido-compartilhado.md) registra as decisões. Em resumo:

1. **Um pedido só.** O envio de **Meu pedido**, da F4, passa pela F10 antes de gravar. A F10 confere a
   montagem com o preço vigente, a ficha técnica (F1 RN 2), a configuração de preparo e o prazo
   (F11 RN 2 e RN 3), o cupom e o total. Se alguma regra recusar, nada é gravado.
2. **Estado com histórico.** Toda mudança de estado do pedido grava data, hora e motivo em
   `pedido_transicao`, venha da F1, da F2, da F4 ou da F10. O "recebido" dos documentos individuais é o
   estado `enviado` do glossário.
3. **Preparo pela F1.** **Iniciar preparo** na fila aciona a baixa da F1, a mesma da tela **Preparo do
   pedido**. Quando o último item fica pronto, a conclusão também passa pela F1, que coloca o pedido de
   entrega na fila de despacho da F2.
4. **Cupom liberado sem produção.** Recusa da baixa, cancelamento pelo cliente (F4) e cancelamento
   pelo gestor antes de concluído liberam o uso. O `PreparoQueLiberaOCupom` decora o serviço de preparo
   da F1 sem alterá-lo.
5. **Taxa e entrega.** Sem geocodificação, a coordenada é o centro da zona com o nome da região. Ela
   estima a taxa no envio e permite que a F2 crie a entrega. A F2 compara o valor do pedido
   (subtotal − desconto) com o mínimo da zona, e o total final usa a taxa gravada no despacho.
6. **Atrasos.** A vigilância roda a cada consulta da fila e do painel e, a cada minuto,
   pelo [VigilanciaDosAtrasos](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/preparo/VigilanciaDosAtrasos.java).
   O alerta único por pedido impede duplicação.

## 3. Como rodar

Igual ao [guia F3–F5](entregaf3-f5.md#3-como-rodar): com o PostgreSQL do `docker-compose.yml`, rode
na raiz

```powershell
.\mvnw.cmd -pl apresentacao-vaadin -am spring-boot:run "-Dspring-boot.run.arguments=--server.port=8090"
```

O Flyway aplica as migrações V017 a V020 e, no perfil `dev`, os seeds V913 a V916. Um banco de dev
criado antes desta entrega recebe as migrações novas por causa do `out-of-order` do perfil.

## 4. Roteiro para apresentar

Na [página inicial](http://localhost:8090/), **Gestor da unidade** abre os menus Cupons, Pedidos,
Estações, Preparo dos produtos e Painel da cozinha; **Atendente ou cozinheiro** abre a Fila de
preparo; **Cliente** abre Meu pedido.

| Tela | Endereço |
| --- | --- |
| Cupons | [localhost:8090/cupons](http://localhost:8090/cupons) |
| Pedidos | [localhost:8090/pedidos](http://localhost:8090/pedidos) |
| Estações | [localhost:8090/estacoes](http://localhost:8090/estacoes) |
| Preparo dos produtos | [localhost:8090/preparo-dos-produtos](http://localhost:8090/preparo-dos-produtos) |
| Fila de preparo | [localhost:8090/fila-de-preparo](http://localhost:8090/fila-de-preparo) |
| Painel da cozinha | [localhost:8090/painel-da-cozinha](http://localhost:8090/painel-da-cozinha) |
| Meu pedido | [localhost:8090/meu-pedido](http://localhost:8090/meu-pedido) |

Em Boa Viagem, o Hambúrguer Clássico está em promoção da F6 por R$ 27,90 e o Duplo custa R$ 39,90.
A zona Boa Viagem cobra R$ 6,00 e isenta pedidos a partir de R$ 40,00.

1. **Cupons.** Confira FILA10 e BEMVINDO ativos, VERAO25 expirado e PRIMAVERA desativado. Clique em
   **Novo cupom**, informe o código `fila10` e salve para ver `já existe cupom com este código`. Troque o
   código, marque Boa Viagem e salve. Desative e reative o cupom novo.
2. **Cupom no pedido.** Em **Meu pedido**, informe nome, `Rua dos Navegantes, 100` e a região
   **Boa Viagem**. Adicione 1 Clássico: subtotal R$ 27,90, taxa R$ 6,00 e total R$ 33,90. Informe
   `FILA10` e clique em **Aplicar cupom**: `o subtotal não atinge o valor mínimo do cupom`. Adicione
   1 Duplo e aplique de novo. O desconto é R$ 10,00, o valor do pedido é R$ 57,80, a taxa fica isenta
   e o total é R$ 57,80. Clique em **Enviar pedido**. O detalhe mostra os valores gravados, o cupom, o
   histórico e o prazo prometido.
3. **Cupom recusado e retirada.** Num rascunho novo, escolha **Retirada na unidade**. A taxa aparece
   como travessão. Aplique `PRIMAVERA`, `VERAO25` e `CENTRO15` para ver os motivos da RN 3.
4. **Fila de preparo.** No perfil da cozinha, o pedido aparece com chegada, prazo, folga e itens por
   estação. Escolha **Fritadeira** no seletor para ver a fila da estação. Clique em **Iniciar preparo**:
   a baixa da F1 é feita e o pedido passa para **Itens em preparo**. Marque cada item como pronto. O
   último conclui o pedido, e a entrega aparece em **Despacho e entregas**.
5. **Pedidos e cancelamento.** Envie outro pedido com FILA10. Em **Pedidos**, clique em **Cancelar** e
   confirme sem motivo para ver `informe o motivo do cancelamento`. Informe o motivo e confirme. Em
   **Cupons**, os usos do FILA10 voltam ao número anterior. **Detalhar** mostra o motivo no histórico.
6. **Estações e produtos.** Com um pedido na fila, tente desativar a **Chapa**: `a estação tem itens
   na fila e não pode ser desativada`. Em **Preparo dos produtos**, a Batata Rústica aparece sem
   configuração. Tente configurá-la no **Forno**: `a estação Forno está inativa`.
7. **Painel da cozinha.** Os pedidos de demonstração prometem 30 minutos depois da criação do banco.
   Quinze minutos depois do prazo, a vigilância grava o alerta com a estação de maior carga. Os
   concluídos do dia aparecem com a diferença entre a conclusão real e o prazo.

## 5. Como repetir os testes

```powershell
.\mvnw.cmd test
.\mvnw.cmd -f dominio-cupom/pom.xml test "-Dcucumber.filter.tags=@f10-rn3"
.\mvnw.cmd -f dominio-preparo/pom.xml test "-Dcucumber.filter.tags=@f11-rn4"
.\mvnw.cmd -pl infraestrutura -am -Pintegracao "-Dtest=CupomPostgresIT,PreparoPostgresIT" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

- **Cucumber.** São 70 cenários da F10 e 46 da F11. Os relatórios ficam em
  `dominio-cupom/target/cucumber-report.html` e `dominio-preparo/target/cucumber-report.html`.
- **Aplicação.** [FilaDePreparoServicoAplicacaoTest](../../aplicacao/src/test/java/br/edu/cesar/filafood/aplicacao/preparo/FilaDePreparoServicoAplicacaoTest.java)
  e [PedidosDaUnidadeServicoAplicacaoTest](../../aplicacao/src/test/java/br/edu/cesar/filafood/aplicacao/cupom/PedidosDaUnidadeServicoAplicacaoTest.java)
  trocam a F1 por um dublê e conferem baixa, conclusão, fila da estação, alerta único e liberação do cupom.
- **PostgreSQL.** [CupomPostgresIT](../../infraestrutura/src/test/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/cupom/CupomPostgresIT.java)
  confere o cupom gravado e relido, o bloqueio do cupom durante a aplicação e o uso único por pedido.
  [PreparoPostgresIT](../../infraestrutura/src/test/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/preparo/PreparoPostgresIT.java)
  confere o nome único da estação, o pedido na cozinha sobre o registro compartilhado e o alerta único.
  Como o `AtendimentoPostgresIT`, sobem PostgreSQL 16 com Testcontainers ou usam o banco de
  `FILAFOOD_IT_JDBC_URL`, `FILAFOOD_IT_DB_USER` e `FILAFOOD_IT_DB_PASSWORD`.
- **Navegador.** Com a aplicação em `8090`, rode `npm.cmd --prefix e2e test -- f10.spec.ts f11.spec.ts`.
  Os testes enviam pedidos, aplicam cupons e movimentam estoque. Use um banco de demonstração.
- **Context Mapper.** `cm validate -i filafood.cml`.
