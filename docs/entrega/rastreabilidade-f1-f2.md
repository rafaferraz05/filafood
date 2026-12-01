# Rastreabilidade — F1 (estoque) e F2 (entrega)

Este mapa fecha a ligação entre regra de negócio, história, implementação, tela e prova. Guias end-to-end: [F1](entregaf1.md) e [F2](entregaf2.md). Ele cobre
somente as funcionalidades sob responsabilidade de Gabriel Rocha (F1/F2); as integrações com F3/F4/F6/F7
permanecem por contrato até os donos desses contextos.

## F1 — Estoque

| RN | História | Implementação principal | Tela | Prova |
| --- | --- | --- | --- | --- |
| RN 1 — cadastro de insumo | ES-01, ES-02 | `InsumoServicoAplicacao`, `Insumo` | `/insumos` | BDD `insumo.feature`; `InsumoServicoAplicacaoTest` |
| RN 2 — ficha técnica | ES-03 | `FichaServicoAplicacao`, `FichaTecnica` | `/ficha-tecnica` | BDD `ficha.feature`; `FichaServicoAplicacaoTest`; E2E de remoção |
| RN 3 — entrada por compra | ES-01 | `EntradaDeInsumoServicoAplicacao`, `MovimentacaoEstoque` | `/insumos/{id}` | BDD `entrada.feature`; integração `EsquemaDoEstoqueIT` |
| RN 4 — baixa por preparo | ES-04 | `BaixaDoPreparoServicoAplicacao`, `NecessidadeDoPedido` | `/preparo` | BDD `baixa.feature`; `PreparoServicoAplicacaoTest` |
| RN 5 — devolução | ES-05 | `DevolucaoDoPreparoServicoAplicacao` | `/preparo` | BDD `devolucao.feature`; verificação de preparo |
| RN 6 — reposição | ES-06, ES-07 | `ConsumoMedioSobrePrazoEEstoqueMinimo` | `/insumos` | BDD `reposicao.feature`; `PoliticaDeReposicaoTest` |
| Concorrência | G-11/G-44 | `InsumoJpa.versao` (`@Version`) | — | `EsquemaDoEstoqueIT.lockOtimista...` |

## F2 — Entrega

| RN | História | Implementação principal | Tela | Prova |
| --- | --- | --- | --- | --- |
| RN 1 — entregador | EN-01 | `EntregadorServicoAplicacao`, `Entregador` | `/entregadores` | BDD `entregador.feature`; `EntregadorServicoAplicacao` |
| RN 2 — zona | EN-02 | `ZonaServicoAplicacao`, `ZonaDeEntrega` | `/zonas-taxas` | BDD `zona.feature`; `PoliticaDeTaxaTest` |
| RN 3 — taxa | EN-03 | `PoliticaDeTaxaPorZona`, `EscolhaDaZona` | `/zonas-taxas` | BDD `taxa.feature`; `PoliticaDeTaxaTest` |
| RN 4 — despacho | EN-04, EN-05 | `DespachoServicoAplicacao`, `MenorCargaMaisAntiga` | `/despacho` | BDD `despacho.feature`; `FluxoDeEntregaAplicacaoTest`; E2E |
| RN 5 — estados | EN-06, EN-07 | `EntregaServicoAplicacao`, `Entrega` | `/minhas-entregas` | BDD `entrega.feature`; E2E de retirada/entrega |
| RN 6 — falha e tentativa | EN-08, EN-09 | `ConsequenciasDaFalha`, `PedidoDaEntregaListener` | `/minhas-entregas` | BDD `tentativa.feature`; `FluxoDeEntregaAplicacaoTest` |
| Concorrência | G-11/G-44 | `EntregaJpa.versao`, `EntregadorJpa.versao` (`@Version`) | — | `EsquemaDaEntregaIT.lockOtimista...` |

## Testes por camada

- **Domínio/BDD:** `dominio-estoque` e `dominio-entrega` com Cucumber e JUnit.
- **Aplicação:** serviços com fakes, incluindo `FluxoDeEntregaAplicacaoTest`.
- **Persistência:** `EsquemaDoEstoqueIT` e `EsquemaDaEntregaIT` com Flyway/Testcontainers e locks.
- **Interface/E2E:** `e2e/tests/f1f2.spec.ts` com Playwright/Chrome.
- **Arquitetura:** `ArquiteturaTest` no módulo de apresentação.

## Fora deste mapa

- F1↔F4 (pedido/preparo real), F2↔F3 (unidade) e F1↔F6 (produto) continuam por adaptadores de
  referência; são itens de integração entre contextos.
- F3–F11, ContextMap e a Parte 2 têm donos e documentos próprios.
