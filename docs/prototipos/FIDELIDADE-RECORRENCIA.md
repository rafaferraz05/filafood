# F8 e F9 — Fidelidade, recompensas e refeições recorrentes

**Responsável:** José Vitor Gomes Veloso (`vitor-veloso`).
**Revisão:** 29/11/2026.
**Situação:** protótipos estáticos e especificações de aceitação. Não há implementação funcional nem execução Cucumber destas funcionalidades nesta etapa.

## Fontes e rastreabilidade

- [Regras F8/F9](../funcionalidades.md): seis regras por funcionalidade e complexidade alta proposta, sujeita à validação acadêmica.
- [Histórias FI-01 a FI-06 e RC-01 a RC-06](../historia-do-usuario.md).
- [Linguagem onipresente](../dominio.md).
- [Aceitação F8](aceitacao/fidelidade.feature): 44 cenários escritos.
- [Aceitação F9](aceitacao/recorrencia.feature): 21 cenários escritos.
- [Manifesto de telas](aceitacao/manifesto.json) e [mapa geral](index.html).

São 41 páginas de estados da F8 e 21 da F9, não 62 telas funcionais independentes. Links navegam entre exemplos; campos não persistem dados. O verificador de protótipos confere estrutura, links e tags, não executa regras de negócio.

## Roteiro F8

1. [Meus pontos](fidelidade/pontos.html): 120 pontos originados de créditos de 81 e 39.
2. [Confirmar resgate](fidelidade/resgate-confirmar.html): recompensa de 80 pontos.
3. [Resgate pendente](fidelidade/resgate-pendente.html): saldo 40, sem entrega isolada.
4. [Resumo do pedido](fidelidade/pedido-resumo.html) e [pedido enviado](fidelidade/pedido-enviado.html): 2 Clássicos pagos e 1 de recompensa; vínculo exclusivo.
5. [Preparo](fidelidade/preparo.html): baixa das 3 porções; [somente produtos pagos](fidelidade/preparo-sem-recompensa.html) se faltar apenas para a recompensa.
6. [Entrega](fidelidade/entrega.html): R$ 39 em produtos pagos geram 39 pontos, saldo 79; confirmação repetida não credita de novo.
7. Alternativas: [cancelar resgate](fidelidade/resgate-cancelar.html), [cancelar pedido](fidelidade/pedido-cancelar.html), [falha definitiva](fidelidade/falha-definitiva.html).
8. Gestão: [catálogo](fidelidade/catalogo.html), [nova recompensa](fidelidade/recompensa-nova.html) e [edição](fidelidade/editar-ativa.html).

Cancelar o resgate pendente devolve pontos; cancelar o pedido libera o resgate para uso futuro sem devolver os pontos. Oferta editada/desativada/excluída não modifica composição e custo já confirmados.

## Roteiro F9

1. [Planos](recorrencia/planos.html) e [novo plano](recorrencia/plano-novo.html).
2. [Revisão](recorrencia/plano-revisar.html): 2 Clássicos, segundas/quartas/sextas, limite R$ 45 em produtos; estimativa R$ 39. Taxa fora do limite.
3. [Plano ativo](recorrencia/plano-ativo.html): primeira geração em 21/10/2026 às 10h; janela prevista 12h–13h, horário de Brasília.
4. [Pedido gerado](recorrencia/pedido-gerado.html): somente um pedido por ocorrência, mesmo com reprocessamento.
5. [Pausa](recorrencia/plano-pausar.html), [retomada](recorrencia/plano-retomado.html), [pulo](recorrencia/ocorrencia-pular.html) e [cancelamento](recorrencia/plano-cancelar.html).
6. Alternativas: [limite excedido](recorrencia/limite-excedido.html), [sem unidade](recorrencia/sem-unidade.html) e [pedido com recompensa](recorrencia/pedido-com-recompensa.html).

Acima do limite não há pedido; sem unidade, o cenário exige pedido recusado pela F4. Pausar/cancelar plano não cancela pedidos anteriores; cancelar um pedido não encerra o plano.

## Contratos necessários — proposta para alinhamento

Não são APIs implementadas nem compromisso assumido pelos demais integrantes.

| Integração | Informações e efeito necessários | Invariante |
| --- | --- | --- |
| F6 → F8/F9 | Identidade, estado, disponibilidade e preço vigente do produto na unidade | Recompensa não altera o preço dos itens pagos; preço recorrente é consultado na geração |
| F4 ↔ F8 | Cliente, pedido, aceite/cancelamento e vínculo de resgate | Um resgate não pertence simultaneamente a dois pedidos |
| F1/F11 ↔ F8 | Composição paga/gratuita e resultado do preparo | Consumo atômico da composição final; sem consumo se nem os pagos forem atendidos |
| F2 → F8 | Identidade do evento, pedido, cliente, confirmação de entrega ou falha definitiva | Crédito único por pedido; falha temporária não libera o resgate |
| F9 → F4 | Identidade da ocorrência, cliente, itens, endereço e limite autorizado | Reenvio retorna o mesmo resultado, sem criar outro pedido |
| F9 ↔ F8 | Pedido recorrente elegível e resgate pendente | Mesma regra de vínculo usada no pedido manual |

A F4/F10 deve fornecer o valor elegível para pontuação após a decisão sobre descontos. O consumidor não deve depender apenas de dados incompletos do evento de entrega.

## Decisões abertas antes da implementação correspondente

| ID | Decisão necessária | O que já é conhecido |
| --- | --- | --- |
| D8-01 | Arredondamento de centavos e base após descontos | 1 ponto por R$ 1 em produtos pagos; taxa e recompensa excluídas |
| D8-02 | Ordem/quantidade de resgates pendentes por pedido | Cenários demonstram um resgate; nenhum pode ser duplicado |
| D8-03 | Benefício em retirada na unidade e cancelamento durante preparo | Crédito atual ocorre após entrega; falta regra específica para essas variantes |
| D9-01 | Antecedência geral, fuso e limite exato para pular | Exemplo gera às 10h, janela 12h–13h; pulo após geração é recusado |
| D9-02 | Recuperar ou encerrar ocorrência atrasada por indisponibilidade | Retomada após pausa voluntária não gera retroativos; queda técnica não está especificada |
| D9-03 | Disputa geração × pausa/pulo/cancelamento e preço × escolha da unidade | Resultado deve ser único; falta definir o instante de decisão e preço usado antes do aceite |

Não assumir aprovação destas políticas a partir de valores fixos de uma tela.

## Modelagem proposta para a próxima etapa

- Fidelidade: conta de fidelidade, movimentação de pontos, recompensa e resgate.
- Recorrência: plano recorrente, item do plano e ocorrência.
- Cliente, produto, unidade, pedido e entrega são referências a outros contextos.
- Separar regras puras, casos de uso, portas de integração, JPA e Vaadin conforme a arquitetura existente.
- Acrescentar CML e relações entre contextos após fechar decisões relevantes; o CML atual ainda cobre F1/F2.
- Débito e criação do resgate devem ser atômicos; unicidade da origem do crédito/devolução e da ocorrência deve ser garantida no banco.
- Concorrência entre processos exige proteção persistente: sincronização de um objeto Java não basta.

## Plano de implementação e comprovação

| Etapa | Resultado verificável |
| --- | --- |
| Especificação atual | Regras, histórias, vocabulário, roteiro e decisões abertas publicados |
| Domínio/CML | Modelo e regras Java; testes Cucumber executando lógica real |
| Persistência | Migrações e adaptadores; testes de transação, unicidade e concorrência |
| Interface | Operações Vaadin gravam dados e permanecem após reinício |
| Integração | Pedido real com recompensa; ocorrência gera pedido e chega à entrega |
| Parte distribuída, com o grupo | Processos separados, broker, recuperação, consistência e benchmark conforme o enunciado |

O CI verde geral não comprova F8/F9 enquanto os cenários forem apenas texto. Alguns cenários de edição/exclusão repetem verificações de desistência; consolidá-los na automação, preservando tags referenciadas pelos HTMLs ou atualizando seus vínculos.

## Contribuição possível à Parte 2 distribuída

Proposta, não implementação: serviço de processamento de ocorrências com broker e consumo de eventos de entrega para fidelidade. Publicação confiável e consumidores idempotentes devem cobrir falha entre gravação e confirmação. Um teste útil derruba o consumidor após gravar o efeito e antes do ack; ao reiniciar, o reprocessamento não pode repetir pontos ou pedidos.

Um lote de ocorrências independentes pode ser candidato a paralelização, mas precisa ter trabalho real suficiente e ganho medido contra a versão sequencial. Não presumir que apenas usar threads atende ao requisito. Arquitetura, benchmark e demonstração de falha são entregas coletivas.

## Uso de IA e limites desta revisão

A consolidação foi produzida com apoio de IA, usando protótipos e cenários existentes. O registro desta interação está em [uso de IA de F8/F9](../uso-ia-vitor-f8-f9.md). A equipe precisa revisar, executar e explicar a implementação futura. Este roteiro não declara testes funcionais realizados nem aprovação acadêmica.
