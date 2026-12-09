# AGENTS.md

## Repository shape
The root `pom.xml` is a Maven aggregator (`br.edu.cesar.filafood:filafood`) for `pai`, `parte1`, the
`dominio-*` modules and the three layers (`aplicacao`, `infraestrutura`, `apresentacao-vaadin`);
`.\mvnw.cmd test` at the root runs all of them.

- **`parte1/`**: Part 1 concurrency prototype in plain Java 21 (package `br/edu/cesar/filafood/`). It stays executable with `java -cp parte1/target/classes`.
- **Domain modules** (`dominio-*/pom.xml`): children of `pai/pom.xml`, each with its own Cucumber/JUnit setup; a single one still runs with `-f`.
  - `dominio-estoque` = F1 (estoque), `dominio-entrega` = F2 (entrega, completa), `dominio-atendimento` = F3–F5 (unidades, pedidos, funcionários), `dominio-cardapio` = F6, `dominio-compras` = F7 (telas `fornecedores` e `compras`), `dominio-cupom` = F10 (cupom e total do pedido), `dominio-preparo` = F11 (fila de preparo e prazo prometido).
- **`aplicacao/`**: serviços de aplicação (`*ServicoAplicacao`), DTOs de leitura e portas `*RepositorioAplicacao`; Spring tx, sem JPA/Vaadin.
- **`infraestrutura/`**: entidades `*Jpa`, `JpaMapeador`, implementações `*RepositorioJpa`, Spring Data e as migrações/seed do Flyway.
- **`apresentacao-vaadin/`**: rotas `*Rota`, layout e o composition root `VaadinAplicacao` (Spring Boot 4.1.2, Vaadin 25.3.4, Actuator; ArchUnit at test scope). Run it with `.\mvnw.cmd -pl apresentacao-vaadin -am spring-boot:run`. Profile `dev` is the default and expects the Postgres from `docker-compose.yml`.
- `docs/` holds the domain source of truth and static prototypes; `docs/prototipos/` is HTML/CSS only.

## Commands (Windows PowerShell; use the wrapper)
```powershell
.\mvnw.cmd test                               # raiz: parte1 + todos os módulos
.\mvnw.cmd -q package                         # empacota tudo
.\mvnw.cmd -pl infraestrutura -am -Pintegracao test      # inclui testes de repositório e concorrência (Docker)
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\e2e-f1f2.ps1  # recria o banco, sobe o app e roda o E2E F1/F2
.\mvnw.cmd -pl apresentacao-vaadin -am spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=dev,verificacao --server.port=8092"  # smoke test das operações no banco de dev
docker compose up -d --wait db                # Postgres do dev (precisa de .env)
.\mvnw.cmd -pl apresentacao-vaadin -am spring-boot:run         # app (8080/8081 são do tailscaled; ver gotchas)
java -cp parte1/target/classes br.edu.cesar.filafood.Main
java -cp parte1/target/classes br.edu.cesar.filafood.CenarioDeCarga

.\mvnw.cmd -f dominio-estoque/pom.xml test    # one module
.\mvnw.cmd -f dominio-atendimento/pom.xml test
node scripts/verificar-prototipos.mjs         # prototype guard
```

- `CenarioDeCarga` is the Part 1 regression check (not JUnit): it must end with `TODOS OS CENARIOS PASSARAM.`; it throws on invariant failure.
- Run one scenario/tag: `.\mvnw.cmd -f dominio-estoque/pom.xml test "-Dcucumber.filter.tags=@f1-rn4"` (quote the argument in PowerShell). Tags such as `@f1-rn4`, `@f4-rn6`, `@f7-rn3` are declared in the `.feature` files.
- `scripts/verificar-prototipos.mjs` needs Node 20.11+ (uses `import.meta.dirname`); there is no `package.json`, so run it directly with `node`, no install step.
- CI exists (`.github/workflows/ci.yml`): the default suite without Docker plus the Testcontainers job. No linter, formatter, typecheck or codegen; don't invent commands. The Maven wrapper is the reliable build entrypoint, and `mvnw` is executable in git for the Linux runners.
- Cucumber reports: `<module>/target/cucumber-report.html`.

## BDD and domain code
- Gherkin is pt-BR (`# language: pt`); steps use `io.cucumber.java.pt.Dado/Quando/Então`.
- Features live under `<module>/src/test/resources/<package path>/`; glue is set in each `src/test/resources/junit-platform.properties`; `RunCucumberTest` is a JUnit Platform `@Suite` selecting the module package. A new module needs both.
- Features assert exact Portuguese rejection messages. Change a message in domain code → update all affected features and the prototype state that cites it.
- `dominio-cardapio` ganhou `src/main` na F6 (`Produto`, `PeriodoPreco`, `ProdutosDoCardapio`); a F6 usa `aplicacao/cardapio` e `infraestrutura/.../jpa/cardapio`.
- `dominio-compras` ganhou `src/main` na F7 com o mesmo desenho: agregado `Fornecedor` com o `ItemDoCatalogo` (RN 1–2), porta `Fornecedores`, os cálculos puros `SugestaoDeCompra` (RN 3) e `EscolhaDoFornecedor` (RN 4) e o agregado `OrdemDeCompra` (RN 5–6, porta `OrdensDeCompra`, tela `ordens-de-compra`). O domínio continua **sem depender de `dominio-estoque`**: item do catálogo e da ordem guardam só o id do insumo, e `aplicacao/compras` cruza os contextos por id. Contrato F7 → F1: `ReceberItemDaOrdem` chama `EntradaDeInsumoServicoAplicacao` (insumo, quantidade, custo gravado na ordem) na mesma transação do recebimento. Ordens enviadas/recebidas parcialmente entram nas "ordens abertas" da sugestão e travam a desativação do fornecedor. `MundoDasCompras` só guarda entradas e dublês; as regras vêm do `src/main`.
- `dominio-atendimento` contains the only JUnit test (`CancelamentoConcorrenteTest`), which races cancellation vs. start-of-preparation; keep it passing.
- F10/F11 (`dominio-cupom`, `dominio-preparo`) não dependem de outros domínios: preço e ficha entram como `ProdutoParaVenda`, taxa como `TaxaEstimada`, baixa como `BaixaDoEstoque`. `aplicacao/cupom` e `aplicacao/preparo` cruzam os contextos. O envio da F4 (`PedidoClienteServicoAplicacao.enviar`) chama `PedidoComCupomServicoAplicacao.preparar` antes de gravar e `gravar` depois; recusa da F10/F11 não grava nada. O estado do pedido continua no registro `pedido`; toda mudança grava `pedido_transicao` (`PedidoJpa.mudarEstado`). `PreparoQueLiberaOCupom` decora o preparo da F1 no `VaadinAplicacao`. Decisões no ADR 0016.
- Domain objects guard shared state with `synchronized` methods; Part 1 uses `BlockingQueue`/`AtomicInteger` and the invariant `aceitos = concluídos + recusados + cancelados`.
- `docs/dominio.md` is the vocabulary source of truth (including explicit "não usar" synonyms); `docs/funcionalidades.md` defines rules F1–F7; `docs/historia-do-usuario.md` maps stories. Use those names in code, tests, and UI, and keep new prose in pt-BR.

## Prototypes (`docs/prototipos/`)
- Static HTML + CSS only: no JavaScript, no server/build step. One file per state, named `<tela>-<estado>.html`; the unsuffixed file is the "with data" state; every action is an `href`.
- Shared `estilo.css`; newer atendimento screens add `atendimento.css`. The top bar switches screens/states; passage between profiles happens only there, never through an in-screen action.
- Keep canonical data consistent across states; error/confirmation states cite `feature:line`; atendimento states that reference BDD use `data-feature`/`data-bdd` matching a tag in `dominio-atendimento` features.
- `scripts/verificar-prototipos.mjs` checks links/anchors for all pages, but strict checks (no JS, unique ids, label/field, BDD tag) only for `atendimento/`, `cardapio/`, `compras/`. It also hard-codes semantic regressions (unit region, order composition). Legacy `estoque/`/`entrega/` currently keep 128 intentional `href="#"` placeholders — don't mass-edit them.
- Plans: `PLANO.md` (estoque/entrega) and `ATENDIMENTO.md` (F3–F5); entry map is `index.html`.

## Gotchas
- Each module has its own gitignored `target/` with possibly stale classes; rebuild before running.
- Ports 8080 and 8081 are taken by `tailscaled` on this machine; run the app with `"-Dspring-boot.run.arguments=--server.port=8090"`.
- A native Windows PostgreSQL service (`postgresql-x64-18`) listens on 5432 on this machine and answers before the container ("autenticação do tipo senha falhou"); set `DB_PORT=5433` in `.env` and in the shell — `docker-compose.yml` and `application-dev.yml` both read it.
- `.env` is not versioned (copy `.env.example`); `docker compose` reads it, but the app needs `DB_PASSWORD` exported in the shell, and the dev profile is the default.
- `db/seed` (V900) só entra no perfil `dev`: semeia Pão, Carne, Queijo e Tomate. V913–V916 (F10/F11) semeiam os cupons dos protótipos, as estações, a configuração de preparo de todos os produtos menos a Batata Rústica, as zonas de Centro e Pina e a fila dos pedidos enviados; as datas são relativas ao dia da criação do banco. V918 (F7) semeia uma ordem de 40 Pão enviada ao Mercado Central, ainda sem recebimento. O runner `verificacao` cadastra um insumo novo por execução e um fornecedor de verificação (inativo e sem catálogo), além de baixar/cancelar o pedido #1337. O runner da F2 (`VerificacaoDeEntregas`, `@Order(2)`) também despacha a fila, conclui uma entrega e falha outra, gerando nova tentativa. Para voltar ao seed limpo, recrie o volume com `docker compose down -v` e suba de novo — o Flyway reaplica as migrações (V001–V009) e o seed (V900–V908).
- Migrations live in `infraestrutura/src/main/resources/db/migration` (`V<nnn>__<descricao>.sql`); `ddl-auto=validate`, so the schema comes only from Flyway. The dev seed occupies versions 900+ (`db/seed`), so a dev database already at 901 needs `spring.flyway.out-of-order=true` (set in `application-dev.yml`) to accept a newer schema migration such as `V002`.
- Vaadin dev mode requires `com.vaadin:vaadin-dev` (already in `apresentacao-vaadin/pom.xml`); `apresentacao-vaadin/src/main/frontend/generated/` and `node_modules/` are generated and gitignored. The production frontend build (`vaadin-maven-plugin`) is not configured yet.
- The app's CSS is the prototype stylesheet: `docs/prototipos/estilo.css` is copied into `META-INF/resources` at build time and loaded by `AppShell` as `/estilo.css`; `app.css` is only the Vaadin delta. Screens use `MainLayout` + the helpers in `apresentacao-vaadin/src/main/java/br/edu/cesar/filafood/apresentacao/layout`, never their own layout/CSS. A screen only appears in the topbar navigation when it is added to `layout/TelaDoMenu` (title + route + `*Rota` class).
- The root `README.md` documents Part 1 and F1/F2; architecture is in `docs/arquitetura.md`; validation/demo guides are `docs/entrega/entregaf1.md` and `docs/entrega/entregaf2.md`; the comparison with `sgb-2025-01` is `docs/entrega/comparacao-com-sgb.md`. Build and module commands are here and in `docs/prototipos/ATENDIMENTO.md`.
- Windows console can show mojibake for pt-BR accents; source files are UTF-8. Don't re-encode files to fix the console.
