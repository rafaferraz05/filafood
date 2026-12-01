# F2 — Entrega: guia end-to-end

> **Escopo deste guia:** funcionalidade **F2 (Entrega)**, de responsabilidade de Gabriel Rocha, e o que
> ela precisa do restante do projeto. Regras em [`funcionalidades.md`](../funcionalidades.md), linguagem
> em [`dominio.md`](../dominio.md), camadas em [`arquitetura.md`](../arquitetura.md) e visão compartilhada
> com a F1 em [`rastreabilidade-f1-f2.md`](rastreabilidade-f1-f2.md).

## 1. O que é a sua parte no Spec

A F2 é a segunda funcionalidade de **complexidade alta**. Ela cobre:

- entregadores e suas zonas;
- zonas de entrega e cálculo da taxa;
- despacho automático para o entregador elegível;
- estados da entrega e timeline;
- retirada, entrega e falha;
- nova tentativa ou cancelamento do pedido;
- atualização do pedido por Observer.

## 2. Estado atual (o que está pronto)

| RN | O que funciona |
| --- | --- |
| RN 1 | cadastro/edição/inativação de entregador, zonas atendidas e carga máxima |
| RN 2 | zonas com centro, raio, raio grátis, valor base, por km, teto e mínimo |
| RN 3 | taxa calculada pela zona que contém o endereço e gravada no despacho |
| RN 4 | despacho automático: ativo, atende a zona, carga < máxima; menor carga e, no empate, última entrega mais antiga |
| RN 5 | `aguardando → despachada → em rota → entregue|falha`, com timeline |
| RN 6 | falha com motivo/observação; nova tentativa ou cancelamento via Observer |

Telas: **Entregadores**, **Zonas e taxas**, **Despacho e entregas** e **Minhas entregas**.

## 3. Fluxo end-to-end

```text
F1 conclui preparo
  └─ AposConcluirPreparo chama DespachoServicoAplicacao.criarEntregaDoPedido
        └─ lê pedido (valor, endereço), escolhe a zona, grava a taxa
        └─ Despacho escolhe o entregador pela estratégia
              └─ sem elegível: entrega AGUARDANDO, aparece na fila
              └─ com elegível: DESPACHADA, assume carga
/despacho
  └─ executa o despacho automático ao abrir e mostra fila/em andamento/timeline
/minhas-entregas
  └─ escolhe entregador e entrega
  └─ DESPACHADA: registrar retirada
  └─ EM_ROTA: registrar entrega ou falha
        └─ falha: nova tentativa ou cancelamento
        └─ Observer PedidoDaEntregaListener atualiza o pedido
```

## 4. Modelo e DDD

| Elemento | Papel |
| --- | --- |
| `Entregador` | agregado: nome, zonas, carga e estado |
| `ZonaDeEntrega` | agregado: centro, raio e parâmetros de taxa |
| `Entrega` | agregado: pedido, zona, entregador, taxa, estado e transições |
| `TransicaoDaEntrega` | registro da timeline |
| `Despacho` | coordena escolha + taxa + fila |
| `PoliticaDeEscolhaDeEntregador` | Strategy de escolha |
| `PoliticaDeTaxa` | Strategy de cálculo |
| `ConsequenciasDaFalha` | decide nova tentativa ou cancelamento |
| `PublicadorDeEventos` / `PedidoDaEntregaListener` | Observer |

A integração com o pedido é feita pela porta `PedidoDaEntregaRepositorioAplicacao`, não por acesso ao
domínio de F4.

## 5. Regras e onde estão

| RN | Implementação principal | Teste |
| --- | --- | --- |
| 1 | `EntregadorServicoAplicacao`, `Entregador` | BDD `entregador.feature` |
| 2 | `ZonaServicoAplicacao`, `ZonaDeEntrega` | BDD `zona.feature` |
| 3 | `PoliticaDeTaxaPorZona`, `EscolhaDaZona` | BDD `taxa.feature`; `PoliticaDeTaxaTest` |
| 4 | `DespachoServicoAplicacao`, `MenorCargaMaisAntiga` | BDD `despacho.feature`; `FluxoDeEntregaAplicacaoTest`; E2E |
| 5 | `EntregaServicoAplicacao`, `Entrega` | BDD `entrega.feature`; E2E |
| 6 | `ConsequenciasDaFalha`, `PedidoDaEntregaListener` | BDD `tentativa.feature`; `FluxoDeEntregaAplicacaoTest` |

**Sobre a escolha do entregador:** a RN 4 usa **zona + capacidade + menor carga + desempate pela última
entrega**. Distância **não** é critério de escolha; ela define a zona e a taxa (RN 3). O modelo não guarda
a posição do entregador.

## 6. Persistência

- Schema `V006__entrega.sql`: `entregador`, `entregador_zona`, `zona_entrega`, `entrega`,
  `transicao_entrega`; valor/endereço no `pedido`.
- `@Version` em `EntregadorJpa` e `EntregaJpa`.
- Seeds: `V905` (entregadores/zonas/entregas), `V906` (pedidos de preparo), `V907` (endereço/valor),
  `V908` (correção de distância dos pedidos de preparo).
- Testes: `EsquemaDaEntregaIT` com Flyway, Hibernate, Postgres/Testcontainers, índices e lock otimista.

## 7. Camada web

| Tela | Rota | Classe |
| --- | --- | --- |
| Entregadores | `/entregadores` | `EntregadoresRota` |
| Zonas e taxas | `/zonas-taxas` | `ZonasTaxasRota` |
| Despacho e entregas | `/despacho` | `DespachoRota` |
| Minhas entregas | `/minhas-entregas` | `MinhasEntregasRota` |

O `/despacho` **não tem mais o botão manual**: abre, executa o despacho automático e oferece apenas
“Atualizar”. Em “Minhas entregas”, o seletor de entregador e o seletor de entrega permitem trocar de
contexto antes de registrar retirada, entrega ou falha.

## 8. Como rodar

```powershell
cd C:\Users\pc\FilaFood

$env:DB_PORT = "5433"
docker compose up -d --wait db

$env:DB_PASSWORD = ((Get-Content .env) | Where-Object { $_ -like 'DB_PASSWORD=*' }) -replace '^DB_PASSWORD=',''
.\mvnw.cmd -pl apresentacao-vaadin -am spring-boot:run "-Dspring-boot.run.arguments=--server.port=8090"
```

Abra `http://localhost:8090`.

### Demonstração F2

1. `/entregadores`: confira Ana, Bruno, Carla e Diego; crie/edite/inative um entregador.
2. `/zonas-taxas`: confira as zonas e o card de exemplos da taxa.
3. `/despacho`: abra a tela; o despacho ocorre automaticamente. Se não houver elegível, a fila mostra o
   motivo.
4. `/minhas-entregas`: selecione o entregador e a entrega; registre a retirada e depois a entrega.
5. Para falha: selecione uma entrega em rota, escolha motivo + observação e registre; confira a nova
   tentativa no `/despacho`.
6. Para recusa do cliente, a primeira falha já cancela o pedido.

## 9. Validação automática

```powershell
.\mvnw.cmd -o test
.\mvnw.cmd -o -pl infraestrutura -am -Pintegracao test
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\e2e-f1f2.ps1
```

O E2E cobre ficha/preparo F1, conclusão do preparo → despacho, troca de entregador/entrega, retirada,
entrega e despacho automático. Ele recria o banco e encerra o app/Chrome no fim.

## 10. Integrações com outras funcionalidades

| Contraparte | O que a F2 precisa | Situação |
| --- | --- | --- |
| **F1 — Estoque** | conclusão do preparo → criar entrega e entrar no despacho | implementado por `AposConcluirPreparo` |
| **F4 — Pedido/Atendimento** | pedido real: id, unidade, valor, endereço/coordenada, estado; cancelamento na falha definitiva | usa `PedidoDaEntregaRepositorioAplicacao` com tabela de referência |
| **F3 — Unidades** | `unidadeId` real e região/endereço da unidade | usa `UnidadeDeDemonstracao` |

As zonas e a taxa continuam sendo da F2. A F3 não deve duplicar o conceito de zona sem alinhamento.

## 11. Aderência ao Spec

| Requisito | F2 |
| --- | --- |
| Funcionalidade completa (não só leitura) | ✅ cadastro, despacho, retirada, entrega e falha |
| Web + banco relacional | ✅ Vaadin + Postgres/Flyway |
| Java/Spring Boot/JPA/Vaadin | ✅ |
| DDD tático/operacional | ✅ agregados, serviços, portas, adapters |
| DDD estratégico | ⚠️ contexto isolado; ContextMap do projeto não fechado |
| Arquitetura limpa | ✅ ArchUnit |
| Padrões | ✅ Strategy de taxa/escolha e Observer de falha |
| BDD + Cucumber | ✅ features de F2 |
| Persistência ORM | ✅ JPA + Flyway + Testcontainers |
| Camada web | ✅ quatro telas |

## 12. Limites e pendências

- Pedido e unidade ainda são referências (F4/F3); falta a integração real.
- O ContextMap completo do projeto não está no CML (ADR 0008).
- O despacho é síncrono e dentro da transação; para eventos externos seria necessário outbox.
- A escolha não usa distância (decisão da RN 4; distância é da taxa).
- O build de produção do Vaadin não está configurado; a demonstração usa dev mode.
- O estado do pedido `ENVIADO` aparece como “aguardando preparo”, mas o valor persistido não mudou.
