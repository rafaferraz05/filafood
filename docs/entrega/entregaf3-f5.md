# F3–F5 — Guia de demonstração de Atendimento

Esta é a entrega de Rafael Ferraz Silva para Unidades (F3, baixa), Pedido do cliente
(F4, média) e Funcionários (F5, baixa). A [rastreabilidade](rastreabilidade-f3-f5.md) liga
cada história à regra, ao Cucumber, ao código e à tela.

O [registro de uso de IA de Rafael](../../DIARIO-IA.md#parte-2-rafael-ferraz-silva-f3-f4-e-f5) descreve os pedidos feitos à IA e as decisões tomadas.

## 1. Os quatro níveis do DDD

| Nível | Onde conferir |
| --- | --- |
| Preliminar | [Vocabulário do domínio](../dominio.md), [histórias de Rafael](../historia-do-usuario.md#9-mapas-das-funcionalidades-de-rafael) e [protótipos de Atendimento](../prototipos/ATENDIMENTO.md) |
| Estratégico | `ContextMap IntegracoesDeAtendimento` em [filafood.cml](../../filafood.cml), com Atendimento, Cardápio, Estoque e Entrega |
| Tático | Agregados `Unidade`, `Pedido` e `Funcionario` no CML e em [dominio-atendimento](../../dominio-atendimento/src/main/java/br/edu/cesar/filafood/dominio/atendimento). As tags do modelo identificam os cenários das [regras F3–F5](../funcionalidades.md) |
| Operacional | Rotas Vaadin, serviços de aplicação, adaptadores JPA, migrações Flyway e testes em PostgreSQL e no navegador |

O **Cardápio** fornece identificação, disponibilidade e preço vigente dos produtos.
O **Estoque** lê a unidade e os itens do pedido, calcula a baixa pela ficha técnica e atualiza seu
estado. A **Entrega** consulta os dados do pedido concluído para calcular a taxa e despachar. Esse
contrato exige coordenadas, presentes nos pedidos de demonstração da F2. O pedido criado em
**Meu pedido** chega a **concluído** e aguarda o fornecimento de coordenadas para o despacho.

## 2. Da tela ao banco

| Funcionalidade | Fluxo | Persistência |
| --- | --- | --- |
| F3 | [UnidadesRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/atendimento/unidade/UnidadesRota.java) → [UnidadeServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/unidade/UnidadeServicoAplicacao.java) → `Unidade` → [UnidadeRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/atendimento/UnidadeRepositorioJpa.java) | [V013](../../infraestrutura/src/main/resources/db/migration/V013__unidade.sql) cria `unidade`. O cadastro preserva identidade e disponibilidade ao editar. |
| F4 | [MeuPedidoRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/atendimento/pedido/MeuPedidoRota.java) → [PedidoClienteServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/pedido/PedidoClienteServicoAplicacao.java) → `Pedido` e `ItemDoPedido` → [PedidoDoClienteRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/PedidoDoClienteRepositorioJpa.java) | [V015](../../infraestrutura/src/main/resources/db/migration/V015__pedido_do_cliente.sql) acrescenta cliente, região, motivo de recusa e dados dos itens às tabelas que o preparo já usava. |
| F5 | [FuncionariosRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/atendimento/funcionario/FuncionariosRota.java) → `GestaoDeFuncionarios` → [FuncionarioProxy](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/funcionario/FuncionarioProxy.java) → [FuncionarioServicoAplicacao](../../aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/atendimento/funcionario/FuncionarioServicoAplicacao.java) → [FuncionarioRepositorioJpa](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/atendimento/FuncionarioRepositorioJpa.java) | [V014](../../infraestrutura/src/main/resources/db/migration/V014__funcionario.sql) cria `funcionario` com referência à unidade da F3. |

O padrão da F5 é o **Proxy de proteção**. A tela usa a mesma interface do serviço real.
O Proxy confere a unidade do gestor a cada chamada antes de delegar a operação. O repositório
também filtra o funcionário pela unidade. [ADR 0015](../adr/0015-proxy-na-gestao-de-funcionarios.md)

O rascunho fica na sessão Vaadin. O envio registra o pedido no banco e o histórico consulta
somente o identificador dessa sessão. Na demonstração, a unidade do gestor também vem da sessão.

### Cancelamento e baixa de estoque

1. O cliente cancela em [DetalhePedidoRota](../../apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/atendimento/pedido/DetalhePedidoRota.java), e a cozinha
   inicia o preparo em **Preparo do pedido**.
2. As duas operações transacionais bloqueiam a mesma linha de `pedido` pelos métodos de
   [PedidoJpaRepository](../../infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/PedidoJpaRepository.java).
3. Se o cliente confirma primeiro, o pedido fica cancelado. Se o preparo confirma primeiro,
   a baixa ocorre pela F1 e a próxima tentativa de cancelamento é recusada. Quando falta saldo,
   o **Detalhe do pedido** mostra a recusa com o insumo que faltou.

## 3. Como rodar

Na raiz do repositório, com Java 21 e Docker em execução, copie `.env.example` para `.env` se
precisar criar o arquivo. No Windows com PostgreSQL já na porta 5432, ajuste `DB_PORT=5433` no
`.env`. Exporte no PowerShell a mesma porta e a mesma senha informadas no arquivo.

```powershell
$env:DB_PORT = '5433'
$env:DB_PASSWORD = '<senha do arquivo .env>'
docker compose up -d --wait db
.\mvnw.cmd -pl apresentacao-vaadin -am spring-boot:run "-Dspring-boot.run.arguments=--server.port=8090"
```

Se o PostgreSQL já estiver disponível, use um banco `filafood` com as credenciais correspondentes
em `DB_USER` e `DB_PASSWORD`, ajuste `DB_PORT` e rode só o comando Maven. Com o perfil `dev`,
o Flyway aplica as migrações e carrega Boa Viagem, Pina, Centro, funcionários e os produtos de teste.

## 4. Roteiro para apresentar

Na [página inicial](http://localhost:8090/), escolha **Administrador da rede** para Unidades,
**Gestor da unidade** para Funcionários, **Cliente** para pedidos ou **Atendente ou cozinheiro**
para o preparo. Na barra superior, **Trocar perfil** volta à seleção.

| Tela | Endereço |
| --- | --- |
| Unidades | [localhost:8090/unidades](http://localhost:8090/unidades) |
| Funcionários | [localhost:8090/funcionarios](http://localhost:8090/funcionarios) |
| Meu pedido | [localhost:8090/meu-pedido](http://localhost:8090/meu-pedido) |
| Meus pedidos | [localhost:8090/meus-pedidos](http://localhost:8090/meus-pedidos) |
| Preparo do pedido | [localhost:8090/preparo](http://localhost:8090/preparo) |

A tela **Preparo do pedido** abre por padrão em Boa Viagem. Use **Unidade do preparo** para
abrir a fila de outra unidade, inclusive quando ela estiver pausada e tiver pedidos já aceitos.

1. **Unidades.** Clique em **Nova unidade**, informe nome e região e salve. Clique em **Pausar**,
   informe o motivo e confirme. Edite o nome, recarregue e clique nele para ver que a pausa e o motivo
   foram preservados. Clique em **Retomar** e confira o estado **disponível**. Teste também
   **Desativar**, **Confirmar desativação** e **Reativar**.
2. **Funcionários.** Selecione **Boa Viagem**. Cadastre um funcionário com nome, função e telefone
   opcional. Confira edição, desativação e reativação. Para demonstrar o Proxy, deixe a edição de
   **Ana** aberta. Em outra aba do mesmo navegador, abra **Funcionários** e selecione **Centro**.
   Volte à primeira aba e clique em **Salvar**. A tela deve mostrar
   `o gestor só pode acessar funcionários da sua unidade`.
3. **Montar e enviar.** Em **Meu pedido**, informe seu nome e `Rua dos Navegantes, 100, Boa Viagem`.
   Confira o preenchimento de **Região de entrega** e a escolha em **Unidade do pedido**.
   Selecione **Hambúrguer Clássico · Boa Viagem**,
   informe a quantidade `1` e clique em **Adicionar**. Clique em **Enviar pedido**. Anote o número
   exibido no detalhe, depois confira-o em **Meus pedidos**. Abra o endereço do detalhe em uma
   janela anônima para conferir o isolamento entre sessões.
4. **Cancelar antes do preparo.** No detalhe, clique em **Cancelar pedido** e **Confirmar cancelamento**.
   Abra **Meus pedidos** e confira o estado **cancelado**. Os saldos de **Insumos** permanecem iguais.
5. **Iniciar o preparo primeiro.** Envie outro pedido igual. Em **Preparo do pedido**, selecione o
   número anotado e clique em **Iniciar preparo e dar baixa**. Recarregue o detalhe do cliente.
   O estado muda para **em preparo** e o botão de cancelar desaparece. Clique em **Concluir preparo**
   na cozinha e recarregue o detalhe para ver **concluído**.
6. **Recusar por falta de saldo.** Envie um pedido com `1000` Hambúrgueres Clássicos. Selecione o
   pedido em **Preparo do pedido** e clique em **Iniciar preparo e dar baixa**. Confira o estado
   **recusado**, o nome do insumo em **Meus pedidos** e os saldos da unidade em **Insumos**.
7. **Encaminhar ao bairro vizinho.** Em **Meu pedido**, escolha primeiro **Centro** como região.
   O catálogo da demonstração fica vazio. Mude a região para **Boa Viagem** e adicione
   **Hambúrguer Clássico · Boa Viagem**. Antes de enviar, abra **Unidades** em outra aba e
   pause apenas **Boa Viagem**. Volte e envie o rascunho. O detalhe deve mostrar **Pina**,
   cuja cobertura adicional inclui Boa Viagem. Em **Preparo do pedido**, selecione **Pina**,
   confira o número e inicie o preparo.
   Recarregue o detalhe para ver **em preparo**. Ao terminar, retome **Boa Viagem**.
8. **Editar cobertura.** Em **Unidades**, abra **Editar** na linha do Pina. No campo
   **Regiões adicionais**, informe os bairros que a unidade atende, separados por vírgulas.
   Salve e abra os detalhes para conferir. Em **Meu pedido**, a primeira sugestão é a unidade da
   região principal. Depois de adicionar itens, remova todos antes de trocar de unidade.
9. **Excluir cadastro.** Em **Unidades** ou **Funcionários**, clique em **Excluir** e confirme.
   A unidade só pode ser excluída quando não houver pedido enviado, em preparo, aguardando
   retirada ou com entrega pendente ou em andamento. O gestor pode excluir um funcionário
   da própria unidade mesmo com pedidos na fila. O cadastro excluído sai das listas e o
   histórico é preservado. Use uma unidade e um funcionário criados para a demonstração.

## 5. Como repetir os testes

```powershell
.\mvnw.cmd test
.\mvnw.cmd -f dominio-atendimento/pom.xml test "-Dcucumber.filter.tags=@f4-rn6"
.\mvnw.cmd -pl infraestrutura -am -Pintegracao "-Dtest=AtendimentoPostgresIT" "-Dsurefire.failIfNoSpecifiedTests=false" test
node scripts/verificar-prototipos.mjs
```

- **Cucumber.** O relatório de Atendimento fica em
  `dominio-atendimento/target/cucumber-report.html`. O comando com `@f4-rn6` isola o cancelamento.
- **PostgreSQL.** [AtendimentoPostgresIT](../../infraestrutura/src/test/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/AtendimentoPostgresIT.java) aplica as migrações com Flyway e valida os
  mapeamentos com Hibernate. Exercita leitura e isolamento do pedido, bloqueio do preparo
  enquanto a transação do cliente está aberta e recusa de cancelamento depois do início do preparo.
  O padrão é subir PostgreSQL 16 com Testcontainers. Para executar em PostgreSQL já instalado,
  use um **banco vazio para testes** e defina `FILAFOOD_IT_JDBC_URL`, `FILAFOOD_IT_DB_USER`
  e `FILAFOOD_IT_DB_PASSWORD` antes de rodar esse teste.
- **Context Mapper.** Na raiz, valide com `cm validate -i filafood.cml` depois de instalar a
  [CLI oficial](https://github.com/ContextMapper/context-mapper-cli#validate-command-usage).
- **Protótipos.** O script verifica todas as áreas do projeto. A execução encontrou links
  quebrados em Avaliação, Fidelidade, Métricas, Recorrência e Validação.

Com a aplicação de teste rodando em `8090`, execute em outro PowerShell.

```powershell
npm.cmd --prefix e2e ci
$env:E2E_CHANNEL = 'msedge'
npm.cmd --prefix e2e test -- f3.spec.ts f4.spec.ts f5.spec.ts
```

O padrão do Playwright é Chrome. A variável acima escolhe Edge quando ele estiver instalado.
Para usar outra porta, ajuste `E2E_PORT`. Os testes cadastram dados e movimentam estoque.
Execute-os em um banco de demonstração e consulte o relatório em `e2e/playwright-report/index.html`.
