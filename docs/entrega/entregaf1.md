# F1 — Estoque: guia end-to-end

> **Escopo deste guia:** funcionalidade **F1 (Estoque)**, de responsabilidade de Gabriel Rocha, e o
> que ela precisa do restante do projeto. A fonte das regras é [`funcionalidades.md`](../funcionalidades.md);
> a linguagem é [`dominio.md`](../dominio.md); o desenho de camadas é [`arquitetura.md`](../arquitetura.md).
> A visão compartilhada com a F2 está em [`rastreabilidade-f1-f2.md`](rastreabilidade-f1-f2.md).

## 1. O que é a sua parte no Spec

O Spec pede uma aplicação **web**, com **banco relacional**, funcionalidade **completa** (não só leitura),
DDD nos níveis preliminar/estratégico/tático/operacional, arquitetura limpa, **4+ padrões**, BDD/Cucumber,
persistência ORM e camada web.

A F1 cobre a funcionalidade de **complexidade alta** “Controle de estoque de insumos com ficha técnica e
reposição”:

- cadastro e edição de insumos;
- ficha técnica por produto e unidade;
- entrada por compra;
- baixa automática por explosão da ficha ao iniciar o preparo;
- devolução ao cancelar o preparo;
- ponto de pedido e sinalização de reposição.

## 2. Estado atual (o que está pronto)

| RN | O que funciona |
| --- | --- |
| RN 1 | CRUD de insumo, nome único por unidade, ativo/inativo, saldo e mínimo |
| RN 2 | ficha por produto/unidade; insumo ativo, quantidade > 0, sem duplicidade; produto sem ficha |
| RN 3 | entrada com quantidade/custo positivos, movimentação imutável, saldo e histórico |
| RN 4 | explosão da ficha e baixa de todos os insumos em uma única transação |
| RN 5 | devolução exata do que foi baixado; segunda devolução recusada |
| RN 6 | consumo médio de 30 dias, ponto de pedido e filtro “a repor” |

Telas: **Início**, **Insumos**, **Detalhe do insumo**, **Ficha técnica** e **Preparo do pedido**.
A conclusão do preparo encaminha o pedido para a F2 (ver §10).

## 3. Fluxo end-to-end

```text
Insumos (/insumos)
  └─ cadastrar/editar/desativar
  └─ Entrada -> detalhe (/insumos/{id}) -> movimentação + saldo + histórico
  └─ Ficha técnica (/ficha-tecnica)
        └─ produto -> adicionar/remover insumo + quantidade por porção
Preparo (/preparo)
  └─ seleciona pedido com itens
  └─ Iniciar preparo
        └─ NecessidadeDoPedido percorre a ficha (Iterator)
        └─ MovimentacaoServicoAplicacao executa validação + baixa (Template Method)
        └─ grava uma saída por insumo e marca o pedido EM_PREPARO
  └─ Concluir preparo
        └─ pedido CONCLUIDO
        └─ F2 cria a entrega e coloca na fila de despacho
  └─ Cancelar preparo
        └─ devolve exatamente as saídas e marca CANCELADO
```

## 4. Modelo e DDD

**Contexto delimitado:** Estoque. Não importa `dominio-entrega` nem `dominio-atendimento`.

| Elemento | Papel |
| --- | --- |
| `Insumo` | agregado: saldo, mínimo, prazo, estado e movimentações |
| `MovimentacaoEstoque` | registro append-only de entrada, saída ou devolução |
| `FichaTecnica` | agregado por produto/unidade; `Iterable<ItemDaFicha>` |
| `ItemDaFicha` | insumo + quantidade por porção |
| `NecessidadeDoPedido` | serviço de domínio que explode a ficha de todos os itens |
| `PoliticaDeReposicao` | Strategy do ponto de pedido |
| `InsumoId`, `FichaTecnicaId`, `ProdutoId`, `MovimentacaoId` | value objects de identidade |

**Níveis DDD**

- **Preliminar:** vocabulário em `docs/dominio.md`, histórias ES-01..ES-07 e protótipos.
- **Estratégico:** contexto Estoque isolado; integrações por portas, não por acesso direto a outro domínio.
  O ContextMap completo do projeto ainda depende dos donos de F3–F11 (ADR 0008).
- **Tático:** agregados, VOs, serviços e repositórios como portas.
- **Operacional:** serviços de aplicação transacionais, adaptadores JPA, migrations, seed e telas.

## 5. Regras e onde estão

| RN | Implementação principal | Teste |
| --- | --- | --- |
| 1 | `InsumoServicoAplicacao`, `Insumo` | BDD `insumo.feature`; `InsumoServicoAplicacaoTest` |
| 2 | `FichaServicoAplicacao`, `FichaTecnica` | BDD `ficha.feature`; `FichaServicoAplicacaoTest` |
| 3 | `EntradaDeInsumoServicoAplicacao`, `MovimentacaoEstoque` | BDD `entrada.feature`; `EsquemaDoEstoqueIT` |
| 4 | `BaixaDoPreparoServicoAplicacao`, `NecessidadeDoPedido` | BDD `consumo.feature`; `PreparoServicoAplicacaoTest` |
| 5 | `DevolucaoDoPreparoServicoAplicacao` | BDD `devolucao.feature`; `PreparoServicoAplicacaoTest` |
| 6 | `ConsumoMedioSobrePrazoEEstoqueMinimo` | BDD `reposicao.feature`; `PoliticaDeReposicaoTest` |

## 6. Persistência

- Entidades JPA separadas do domínio: `InsumoJpa`, `MovimentacaoEstoqueJpa`, `FichaTecnicaJpa`,
  `ItemFichaTecnicaJpa`, `ProdutoJpa`, `PedidoJpa`, `ItemPedidoJpa`.
- `JpaMapeador` converte domínio ↔ JPA; `movimentacao_estoque` é append-only.
- Schema Flyway: `V001` (insumo/movimentação), `V002` (produto/ficha), `V003` (pedido de referência),
  `V009` (versão otimista do insumo).
- `ddl-auto: validate`: o Hibernate valida o mapeamento contra o schema.
- `@Version` em `InsumoJpa`: duas transações concorrentes não sobrescrevem o saldo; a segunda recebe
  conflito de lock otimista.
- Testes: `EsquemaDoEstoqueIT` com Flyway, Hibernate, Postgres/Testcontainers, constraints e lock.

## 7. Camada web

| Tela | Rota | Classe |
| --- | --- | --- |
| Início | `/` | `InicioRota` |
| Insumos | `/insumos` | `InsumosPesquisarRota` |
| Detalhe do insumo | `/insumos/{id}` | `InsumoDetalheRota` |
| Ficha técnica | `/ficha-tecnica` | `FichaTecnicaRota` |
| Preparo | `/preparo` | `PreparoRota` |

Todas usam `MainLayout`, `Topbar` e `TelaDoMenu`. O CSS base é o protótipo (`docs/prototipos/estilo.css`);
`filafood-app.css` contém apenas o delta.

## 8. Como rodar

```powershell
cd C:\Users\pc\FilaFood

$env:DB_PORT = "5433"
docker compose up -d --wait db

$env:DB_PASSWORD = ((Get-Content .env) | Where-Object { $_ -like 'DB_PASSWORD=*' }) -replace '^DB_PASSWORD=',''
.\mvnw.cmd -pl apresentacao-vaadin -am spring-boot:run "-Dspring-boot.run.arguments=--server.port=8090"
```

Abra `http://localhost:8090`. O seed de dev cria Pão, Carne, Queijo e Tomate, os produtos/fichas e os
pedidos de preparo.

### Demonstração F1 (5 minutos)

1. `/insumos`: confira saldos e badges “a repor”.
2. Edite um insumo; tente nome duplicado (recusa).
3. Registre uma entrada e veja o histórico/saldo.
4. `/ficha-tecnica`: remova o Tomate do Clássico e readicione; tente duplicar (recusa).
5. `/preparo`: selecione um pedido, inicie a baixa e confira os saldos; cancele e confira a devolução.
6. Repita do zero com `docker compose down -v` se necessário.

## 9. Validação automática

```powershell
.\mvnw.cmd -o test
.\mvnw.cmd -o -pl infraestrutura -am -Pintegracao test
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\e2e-f1f2.ps1
```

O script E2E recria o banco, sobe o app, roda Playwright/Chrome e limpa o processo. Use
`-KeepDatabase` para preservar o seed.

## 10. Integrações com outras funcionalidades

| Contraparte | O que a F1 precisa | Situação |
| --- | --- | --- |
| **F4 — Pedido/Atendimento** | pedido real: id, unidade, itens, estado; comandos de iniciar/concluir/cancelar | usa `PedidoRepositorioAplicacao` com tabela de referência |
| **F6 — Cardápio** | produtos da unidade: id e nome | usa `ProdutoRepositorioAplicacao` com dados de referência |
| **F7 — Compras** | recebimento que gere entrada no estoque | opcional; entrada manual já funciona |
| **F2 — Entrega** | ao concluir o preparo, criar a entrega e entrar no despacho | implementado via `AposConcluirPreparo` + `DespachoServicoAplicacao` |

Contrato de integração: a F4 deve ser a fonte da verdade do estado do pedido; a F1 não deve continuar
escrevendo direto na tabela de referência quando a F4 existir. A F7 não deve escrever direto em
`movimentacao_estoque`: deve chamar `EntradaDeInsumoServicoAplicacao`.

## 11. Aderência ao Spec

| Requisito | F1 |
| --- | --- |
| Funcionalidade completa (não só leitura) | ✅ escrita em cadastro, entrada, baixa e devolução |
| Web + banco relacional | ✅ Vaadin + Postgres/Flyway |
| Java/Spring Boot/JPA/Vaadin | ✅ |
| DDD preliminar/operacional/tático | ✅ |
| DDD estratégico | ⚠️ contexto isolado; ContextMap do projeto não fechado |
| Arquitetura limpa | ✅ ArchUnit |
| Padrões | ✅ Iterator, Template Method, Strategy (Observer fica na F2) |
| BDD + Cucumber | ✅ features de F1 |
| Persistência ORM | ✅ JPA + Flyway + Testcontainers |
| Camada web | ✅ cinco telas |

## 12. Limites e pendências

- Pedido e produto ainda são **referências** (F4/F6); a integração real é o principal item externo.
- O ContextMap completo do projeto não está no CML (ADR 0008).
- F7 ainda não gera entrada automaticamente; a entrada é manual.
- O build de produção do Vaadin não está configurado; a demonstração usa dev mode.
- O estado `ENVIADO` aparece na UI como **“aguardando preparo”**, mas o valor persistido continua
  `ENVIADO` para compatibilidade.
