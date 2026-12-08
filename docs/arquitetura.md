# Arquitetura do FilaFood

Este documento descreve o código que existe hoje: como o repositório está dividido, por onde uma
operação passa, como o DDD aparece na prática e onde cada padrão de projeto mora. As decisões estão
nos [ADRs](adr/) e as convenções em [padroes-do-projeto.md](padroes-do-projeto.md).

A estrutura segue o modelo de referência do professor
([`sgb-2025-01`](https://github.com/profsauloaraujo/sgb-2025-01)): `pai` para o build, domínio sem
framework, `aplicacao`, `infraestrutura` e `apresentacao-vaadin`. A decisão e os desvios conscientes
estão no [ADR 0012](adr/0012-estrutura-e-nomenclatura-do-modelo.md).

## 1. Módulos

```text
filafood (pom agregador: só <modules>)
├── pai/                     pai do build: properties, BOMs (JUnit → Vaadin → Boot), plugins
├── parte1/                  protótipo de concorrência da Parte 1 (Java puro, executável)
├── dominio-estoque/         F1 — modelo tático, BDD Cucumber, zero framework
├── dominio-entrega/         F2 — entrega (Entregador, ZonaDeEntrega, Entrega; main desde a F2)
├── dominio-atendimento/     F3–F5
├── dominio-cardapio/        F6 — cardápio (Produto, PeriodoPreco; main desde a F6)
├── dominio-compras/         F7 (Fornecedor, catálogo, sugestão e escolha)
├── dominio-fidelidade/      F8 (conta, pontos e recompensas)
├── dominio-recorrencia/     F9 (planos e ocorrências)
├── aplicacao/               serviços de aplicação e portas
├── infraestrutura/          mapeamentos JPA, adaptadores e Flyway
└── apresentacao-vaadin/     rotas Vaadin e composition root
```

A direção da dependência é sempre para dentro: `apresentacao-vaadin → aplicacao → dominio-*` e
`infraestrutura → aplicacao/dominio-*`. A apresentação depende da infraestrutura apenas em runtime,
para que nenhuma tela compile contra JPA. O domínio compila sem Spring, sem JPA e sem Vaadin — e isso
é cobrado por teste (`ArquiteturaTest`).

## 2. Camadas e pacotes

```text
dominio-estoque/src/main/java/br/edu/cesar/filafood/dominio/estoque/
├── insumo/      Insumo, InsumoId, InsumoRepositorio, InsumoServico, MovimentacaoEstoque
├── ficha/       FichaTecnica, FichaTecnicaId, ItemDaFicha, ProdutoId,
│                FichaTecnicaRepositorio, FichaTecnicaServico
├── consumo/     ItemDoPedido, NecessidadeDoPedido
├── reposicao/   PoliticaDeReposicao, ConsumoMedioSobrePrazoEEstoqueMinimo, SemReposicao
└── package-info.java em cada pacote

aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/estoque/
├── insumo/          InsumoServicoAplicacao, InsumoResumo, InsumoDetalhe, NovoInsumo, ...
├── ficha/           FichaServicoAplicacao, FichasDaUnidade, FichaDetalhe, ...
├── preparo/         PreparoServicoAplicacao, PreparoDetalhe, BaixaDePreparo, ...
├── movimentacao/    MovimentacaoServicoAplicacao (Template Method) + Entrada/Baixa/Devolução
├── produto/         ProdutoRepositorioAplicacao, ProdutoResumo
└── pedido/          PedidoRepositorioAplicacao, PedidoParaPreparo

infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/
├── InsumoJpa, MovimentacaoEstoqueJpa, FichaTecnicaJpa, ItemFichaTecnicaJpa, ProdutoJpa, PedidoJpa...
├── JpaMapeador
├── InsumoJpaRepository, FichaTecnicaJpaRepository, ProdutoJpaRepository, PedidoJpaRepository
└── InsumoRepositorioJpa, FichaTecnicaRepositorioJpa, ProdutoRepositorioAplicacaoJpa,
    PedidoRepositorioAplicacaoJpa
aplicacao/src/main/java/br/edu/cesar/filafood/aplicacao/entrega/
├── entregador/      EntregadorServicoAplicacao, EntregadorResumo, NovoEntregador, ...
├── zona/            ZonaServicoAplicacao, ZonaResumo, ExemploDeTaxa, ...
├── despacho/        DespachoServicoAplicacao, FilaDaUnidadeResumo, ...
├── entrega/         EntregaServicoAplicacao, EntregaResumo, ResultadoDaFalha, ...
├── pedido/          PedidoDaEntregaRepositorioAplicacao
└── evento/          PublicadorDeEventos, OuvinteDeEventosDeEntrega, PedidoDaEntregaListener

infraestrutura/src/main/java/br/edu/cesar/filafood/infraestrutura/persistencia/jpa/entrega/
├── EntregadorJpa, ZonaEntregaJpa, EntregaJpa, TransicaoEntregaJpa
├── EntregaJpaMapeador
├── *JpaRepository
└── *RepositorioJpa

infraestrutura/src/main/resources/db/{migration,seed}/

apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/
├── VaadinAplicacao.java       @SpringBootApplication + @Bean de todos os serviços
└── apresentacao/
    ├── layout/                AppShell, MainLayout, Topbar, TelaDoMenu, componentes
    ├── estoque/inicio/        InicioRota
    ├── estoque/insumo/        InsumosPesquisarRota, InsumoDetalheRota
    ├── estoque/ficha/         FichaTecnicaRota
    ├── estoque/preparo/       PreparoRota
    ├── cardapio/              CardapioRota
    ├── entrega/entregador/    EntregadoresRota
    ├── entrega/zona/          ZonasTaxasRota
    ├── entrega/despacho/      DespachoRota
    ├── entrega/entrega/       MinhasEntregasRota
    ├── config/                UnidadeDeDemonstracao, PedidoDeDemonstracao
    └── verificacao/           VerificacaoDeOperacoes e VerificacaoDeEntregas
```

| Regra (ArchUnit) | O que impede |
| --- | --- |
| Vaadin só em `apresentacao..` | domínio, aplicação ou infraestrutura importando componente de tela |
| `aplicacao` não depende de `infraestrutura`/`apresentacao` | serviço de aplicação chamando JPA ou Vaadin direto |
| `apresentacao` não depende de `infraestrutura` | tela consultando banco sem passar por serviço |
| `infraestrutura` não depende de `apresentacao` | persistência conhecendo tela |
| `dominio..` sem Spring/JPA/Vaadin e sem as outras camadas | domínio virando entidade anêmica com anotação |

## 3. O caminho de uma operação

Exemplo: abrir a ficha técnica.

1. `FichaTecnicaRota` (rota `/ficha-tecnica`) monta o DOM do protótipo e chama
   `FichaServicoAplicacao.pesquisarResumos`.
2. `FichaServicoAplicacao` é `@Transactional(readOnly = true)` e devolve DTOs (`FichasDaUnidade`,
   `FichaDetalhe`, `ItemDaFichaResumo`). O limite transacional é do serviço de aplicação.
3. Ele fala com as portas `FichaTecnicaRepositorio` (domínio) e `ProdutoRepositorioAplicacao`
   (aplicação).
4. Quem implementa é `FichaTecnicaRepositorioJpa` → `FichaTecnicaJpaRepository` (`@EntityGraph`) →
   `JpaMapeador`, que converte `FichaTecnicaJpa`/`ItemFichaTecnicaJpa` no agregado.
5. A rota nunca vê entidade JPA; recebe `record`s prontos.

Escrita: `PreparoRota` → `PreparoServicoAplicacao.iniciar` → `BaixaDoPreparoServicoAplicacao`
(Template Method) → `InsumoRepositorioJpa`. Se faltar saldo de qualquer insumo, a validação roda
antes de gravar movimentações. Para pedidos da F4, a transação registra a recusa com seu motivo.

Atendimento segue o mesmo caminho. O cancelamento pelo cliente e a baixa pelo preparo
bloqueiam a mesma linha do pedido no PostgreSQL para validar a transição com o estado atual.
O [guia de F3–F5](entrega/entregaf3-f5.md) liga as rotas aos serviços e aos adaptadores JPA.

A fiação inteira — repositório → serviço de domínio → serviço de aplicação → rota — está em
`VaadinAplicacao`: abrir esse arquivo é ver quem depende de quem.

## 4. DDD na prática

- **Linguagem onipresente:** `docs/dominio.md` §3; nomes de classe, tela, cenário e mensagem saem de
  lá (o §4 lista sinônimos proibidos).
- **Contextos delimitados como módulos:** os módulos `dominio-*` permanecem independentes.
  Na aplicação, Atendimento consulta produtos e preços do Cardápio por `ProdutosDoCardapio`.
  O adaptador de `PedidoRepositorioAplicacao` traduz a composição do pedido para o preparo.
- **Agregados:** `Insumo` (raiz; `MovimentacaoEstoque` append-only; `InsumoId`/`MovimentacaoId` como
  value objects), `FichaTecnica` (raiz; `ItemDaFicha`; `FichaTecnicaId`/`ProdutoId`).
- **Serviços de domínio:** `InsumoServico`, `FichaTecnicaServico`, `NecessidadeDoPedido` e
  `PoliticaDeReposicao` (RN 6). As antigas fixtures de BDD (`EstoqueDaUnidade`,
  `FichasTecnicasDaUnidade`, `PreparoDoPedido`, `DevolucaoDoPreparo`) saíram de `src/main` e vivem
  em `dominio-estoque/src/test/.../infraestrutura/persistencia/memoria/`.
- **Portas:** `InsumoRepositorio`, `FichaTecnicaRepositorio` (domínio);
  `ProdutoRepositorioAplicacao`, `PedidoRepositorioAplicacao` (aplicação).
- **Modelagem em CML:** [`filafood.cml`](../filafood.cml) registra o mapa das integrações de
  Atendimento e os modelos táticos de Estoque, Entrega e Atendimento.

## 5. Padrões de projeto

Padrões usados em Estoque, Entrega e Atendimento.

| Padrão | Onde | Para quê |
| --- | --- | --- |
| Iterator | `FichaTecnica implements Iterable<ItemDaFicha>` | a explosão e a tela percorrem os itens sem receber a coleção interna |
| Template Method | `MovimentacaoServicoAplicacao<C>` | entrada, baixa e devolução no mesmo fluxo transacional |
| Strategy | `PoliticaDeReposicao` (F1), `PoliticaDeTaxa` e `PoliticaDeEscolhaDeEntregador` (F2) | trocar fórmula/política sem tocar nos serviços; beans em `VaadinAplicacao` |
| Observer | `PublicadorDeEventos` + `PedidoDaEntregaListener` | a falha da entrega cancela o pedido sem o serviço de entrega conhecer essa consequência |
| Proxy | `FuncionarioProxy` implementa `GestaoDeFuncionarios` | verifica a unidade do gestor antes de delegar a consulta ou alteração ao serviço da F5 |

As subclasses do Template Method são `EntradaDeInsumoServicoAplicacao`,
`BaixaDoPreparoServicoAplicacao` e `DevolucaoDoPreparoServicoAplicacao`.

## 6. Persistência

| Migração | Conteúdo |
| --- | --- |
| `V001` | `insumo`, `movimentacao_estoque` (checks de tipo, motivo, quantidade e custo) |
| `V002` | `produto`, `ficha_tecnica`, `item_ficha_tecnica` |
| `V003` | tabelas iniciais de `pedido` e `item_pedido` para o preparo |
| `V005` | tabelas de compras (F7) |
| `V006` | `entregador`, `entregador_zona`, `zona_entrega`, `entrega`, `transicao_entrega`; valor/endereço no `pedido` |
| `V007` | recorrência (F9) |
| `V008` | fidelidade (F8) |
| `V009` | versão otimista em `insumo` |
| `V013` | unidades de Atendimento (F3) |
| `V014` | funcionários vinculados à unidade (F5) |
| `V015` | dados do cliente, região, motivo de recusa e composição dos pedidos da F4 |
| `V016` | regiões adicionais de atendimento por unidade |
| `V900..V912` | dados de demonstração, incluindo estoque, cardápio, pedidos, unidades e funcionários |

`ddl-auto: validate`: o schema vem só do Flyway e o Hibernate falha no boot se o mapeamento divergir.
`movimentacao_estoque` é append-only: nenhum caminho de código altera ou apaga movimentação.

## 7. Web

- Casca única `MainLayout` (`.casca > .app > topbar + main.conteudo`), com a `Topbar` e a navegação
  vinda de `TelaDoMenu` (título, rota, classe da `*Rota` e perfis). A página inicial aponta para as
  telas de entrada. O perfil do menu vem da rota e, no Cardápio compartilhado, da origem do link.
  A escolha é de navegação na demonstração e os links diretos continuam disponíveis.
- O CSS é o do protótipo: `docs/prototipos/estilo.css` é copiado no build para `META-INF/resources` e
  carregado pelo `AppShell`; `filafood-app.css` traz só o delta (outlet, diálogo, navegação, Lumo).
- Componentes nativos (`Div`, `Span`, `Input`, `NativeButton`, `table`) onde o CSS do protótipo mira
  HTML; componente Vaadin só quando não há equivalente visual.

## 8. Decisões

| ADR | Assunto |
| --- | --- |
| 0001 | layout do build (agregador e módulos) |
| 0002 | camada web com Vaadin |
| 0003 | banco e migração com Flyway |
| 0004 | mapeamento JPA separado do domínio |
| 0005 | integração entre contextos síncrona, com eventos in-process |
| 0006 | perfil sem login na demonstração |
| 0007 | teste de interface com Playwright (implementado em `e2e/`) |
| 0008 | escopo do CML: tático de F1/F2 |
| 0009 | teste de integração sem Spring Test (Testcontainers) |
| 0010 | padrões de projeto em F1 |
| 0011 | pedido de referência enquanto a F4 não existe |
| 0012 | estrutura e nomenclatura do modelo de referência (`pai`, `aplicacao`, `infraestrutura`, `apresentacao-vaadin`) |
| 0013 | F2 entrega: modelo, persistência e Observer |
| 0014 | Parte 2: mensageria assíncrona com RabbitMQ (substitui a 0005 em `parte2/`) |
| [0015](adr/0015-proxy-na-gestao-de-funcionarios.md) | Proxy de proteção em Funcionários |

## 9. Limites conhecidos

- O despacho da F2 exige coordenadas. Os pedidos criados na F4 registram o endereço textual
  e a região de entrega.
- A concorrência do monolito tem bloqueio otimista (`@Version`) em insumos e bloqueio pessimista
  na linha do pedido na disputa entre cancelamento e preparo. A [Parte 2](../parte2/docs/consistencia.md)
  documenta o controle de concorrência do sistema distribuído.
- Build de produção do Vaadin não está configurado; a aplicação roda em dev mode.

## 10. Comparação com o SGB-2025-01

O mapa detalhado de módulos, nomes e diferenças conscientes está em
[`comparacao-com-sgb.md`](entrega/comparacao-com-sgb.md). Em resumo: o FilaFood mantém o mesmo
desenho `pai`/`dominio-*`/`aplicacao`/`infraestrutura`/`apresentacao-vaadin`; usa somente Vaadin; não
materializou `dominio-compartilhado`; e o CML cobre o tático de F1/F2/F8/F9, sem ContextMap (ADR 0008).
