# FilaFood × SGB-2025-01: guia de leitura para o professor

Este documento compara o FilaFood com o modelo de referência
[`profsauloaraujo/sgb-2025-01`](https://github.com/profsauloaraujo/sgb-2025-01) e indica o que é
intencionalmente diferente. O objetivo é que a arquitetura do FilaFood seja lida sem surpresa: o
professor deve reconhecer o mesmo desenho de módulos, camadas e nomes, e encontrar as adaptações
documentadas.

A decisão geral está no [ADR 0012](../adr/0012-estrutura-e-nomenclatura-do-modelo.md); o escopo
tático do CML está no [ADR 0008](../adr/0008-cml-escopo-tatico-f1-f2.md).

## 1. Mapa dos módulos

| SGB-2025-01 | FilaFood | Situação |
| --- | --- | --- |
| `pai` | `pai` | mesmo papel: parent POM, BOMs e plugins |
| `dominio-acervo`, `dominio-administracao`, `dominio-analise` | `dominio-estoque`, `dominio-entrega`, `dominio-atendimento`, `dominio-cardapio`, `dominio-compras`, `dominio-fidelidade`, `dominio-recorrencia` | um módulo por contexto; F1/F2 são os contextos deste guia |
| `dominio-compartilhado` | **não existe** | ADR 0012: ainda não há VO/evento compartilhado; as integrações F1/F2 usam portas de aplicação |
| `aplicacao` | `aplicacao` | mesmos `*ServicoAplicacao`, `*Resumo`/`*Detalhe` e `*RepositorioAplicacao` |
| `infraestrutura` | `infraestrutura` | mesmas `*Jpa`, `JpaMapeador`, `*JpaRepository`, `*RepositorioJpa` e Flyway |
| `apresentacao-vaadin` | `apresentacao-vaadin` | mesmas rotas `*Rota` e composition root |
| `apresentacao-backend` / `apresentacao-frontend` | **não existem** | o FilaFood escolheu Vaadin como única apresentação, permitido pelo Spec |
| `parte1` | `parte1` | artefato extra da Parte 1, fora do DDD de F1/F2 |

## 2. O que é igual e deve ser reconhecido

- **Build:** a raiz é agregadora; a configuração comum fica em `pai/pom.xml`.
- **Direção das dependências:** `apresentacao-vaadin → aplicacao → dominio-*` e
  `infraestrutura → aplicacao/dominio-*`; o domínio não conhece Spring/JPA/Vaadin.
- **Nomes:** `X`/`XId`; `XRepositorio`; `XServico`; `XServicoAplicacao`; `XRepositorioAplicacao`;
  `XJpa`/`JpaMapeador`/`XJpaRepository`/`XRepositorioJpa`; `XRota`.
- **Composition root:** `VaadinAplicacao` declara os `@Bean` de domínio/aplicação; adaptadores e
  mapeadores são `@Component` escaneados.
- **BDD:** cada `dominio-*` tem `RunCucumberTest`, features em pt-BR e relatório em
  `target/cucumber-report.html`.
- **Persistência:** entidades JPA separadas do domínio; Flyway com `ddl-auto: validate`; testes de
  integração com Postgres/Testcontainers.

## 3. Diferenças conscientes

| Diferença | Por que | Onde está documentado |
| --- | --- | --- |
| Sem `dominio-compartilhado` | Os contextos F1/F2 ainda não têm VO/evento comum; a integração é feita por portas de aplicação. O enum `EstadoDoPedido` existe nos dois domínios com um comentário explicando a duplicação. | ADR 0012; Javadoc dos enums |
| Sem `apresentacao-backend`/`frontend` | O Spec aceita Angular ou Vaadin; o FilaFood usa apenas Vaadin. | ADR 0012 |
| Sem `ModelMapper` | `JpaMapeador` explícito, sem reflexão. | ADR 0012 |
| Injeção por construtor | Mantém serviços testáveis sem Spring; o exemplo usa campo com `@Autowired`. | ADR 0012 |
| `@Transactional` nos serviços de aplicação | A baixa/devolução da F1 envolve vários agregados e precisa de limite transacional explícito. | ADR 0012 |
| Event bus na aplicação | `PublicadorDeEventos`, `BarramentoDeEventosSimples` e `PedidoDaEntregaListener` ficam em `aplicacao.entrega.evento`, não em `dominio-compartilhado`. O Observer continua real e desacopla a F2 do pedido. | ADR 0010/0013; `docs/entrega/entregaf2.md` |
| CML sem ContextMap | O `filafood.cml` cobre o tático de Estoque, Entrega, Fidelidade e Recorrência; o ContextMap depende dos contratos de F3–F11. | ADR 0008 |
| Vaadin com o CSS do protótipo | Em vez de `Grid`/`VerticalLayout` padrão, as telas usam os componentes e o CSS de `docs/prototipos/`. A camada é a mesma; muda a fidelidade visual. | `docs/arquitetura.md` §7 |

## 4. O que o professor deve olhar primeiro

1. **Raiz:** `pom.xml` (agregador) e `pai/pom.xml` (build).
2. **Contratos:** `dominio-estoque/.../insumo`, `.../ficha`, `.../consumo` e
   `dominio-entrega/.../entrega`, `.../despacho`, `.../zona`.
3. **Casos de uso:** `aplicacao/.../estoque` e `aplicacao/.../entrega`; repare que as portas
   `*RepositorioAplicacao` isolam F4/F3/F6.
4. **Adaptadores:** `infraestrutura/.../persistencia/jpa` e as migrations em `db/migration`/`db/seed`.
5. **Composition root:** `apresentacao-vaadin/.../VaadinAplicacao.java`.
6. **Telas:** `apresentacao-vaadin/.../apresentacao/{estoque,entrega}`.
7. **Provas:** `ArquiteturaTest`, `RunCucumberTest`, `EsquemaDoEstoqueIT`, `EsquemaDaEntregaIT`,
   `e2e/tests/f1f2.spec.ts`.

## 5. Diferença que mais pode chamar atenção

O exemplo tem `ContextMap` no CML e um módulo `dominio-compartilhado`. O FilaFood **ainda não tem
esses dois elementos**:

- o CML é tático e não desenha relações entre contextos (ADR 0008);
- não há shared kernel materializado; as integrações são portas/adaptadores em `aplicacao`.

Isso é uma decisão de escopo, não um esquecimento. Para a entrega F1/F2, as portas
`PedidoRepositorioAplicacao`, `ProdutoRepositorioAplicacao` e
`PedidoDaEntregaRepositorioAplicacao` deixam explícito o que falta para a integração real com F4/F3/F6.
Quando esses contextos fecharem seus contratos, o próximo passo natural é mover os tipos realmente
compartilhados para `dominio-compartilhado` e desenhar o `ContextMap`.

## 6. Como demonstrar a arquitetura em 2 minutos

```text
pai → dominio-* (sem framework) → aplicacao (portas/transações) → infraestrutura (JPA/Flyway)
                                                     ↘ apresentacao-vaadin (rotas + composition root)
```

- Abra `VaadinAplicacao` e mostre os `@Bean`.
- Abra `DespachoServicoAplicacao` e mostre a porta do pedido e o `Despacho` (Strategy).
- Abra `PreparoServicoAplicacao` e mostre `AposConcluirPreparo` ligando F1→F2.
- Abra `PedidoDaEntregaListener` e mostre o Observer.
- Rode `ArquiteturaTest` e `RunCucumberTest` para provar as regras.
