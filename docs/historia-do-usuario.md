
> Nível preliminar do DDD. Gabriel Rocha responde por F1/F2; Rafael Ferraz Silva por F3/F4/F5; F6 (Cardápio) e F7 (Compras) foram incorporadas conforme o documento de requisitos; Abner responde por F10 (Cupom e total) e F11 (Fila de preparo).
>
> O vocabulário segue `docs/dominio.md`, e cada história aponta para a regra de negócio que a
> implementa, em `docs/funcionalidades.md`.

## 1. Como ler o mapa

- **Backbone** (seção 2): a jornada do usuário, na horizontal, em ordem cronológica.
- **Mapa** (seções 4 e 6): as histórias sob cada etapa do backbone, mais os cadastros que alimentam
  a etapa, na vertical, distribuídas por entrega. O que está mais acima entra primeiro.
- **Fatias**, ou entregas: dois incrementos por funcionalidade. A entrega 1 é o mínimo que já entrega valor ponta a ponta.
- **Catálogos** (seções 5, 7, 10 e 11): as histórias escritas por extenso, com ator e rastreabilidade.

Nenhuma funcionalidade é apenas leitura. Os cadastros permitem manutenção; o pedido permite
montagem, envio e cancelamento. Algumas histórias isoladas são consulta dentro desse ciclo.

## 2. Backbone do produto

| # | Etapa da jornada | Responsável |
| --- | --- | --- |
| 1 | Cliente monta, envia, acompanha e cancela enquanto permitido | Rafael Ferraz Silva (Funcionalidade 4) |
| 2 | Unidade recebe e prepara o pedido | Abner (Funcionalidade 11) |
| 3 | Insumos são consumidos pela ficha técnica | Gabriel Rocha (Funcionalidade 1) |
| 4 | Estoque é reposto a partir do consumo | Gabriel Rocha (Funcionalidade 1) |
| 5 | Pedido pronto entra na fila de despacho | Gabriel Rocha (Funcionalidade 2) |
| 6 | Entregador é escolhido e a entrega é despachada | Gabriel Rocha (Funcionalidade 2) |
| 7 | Entrega é concluída ou falha | Gabriel Rocha (Funcionalidade 2) |
| 8 | Cliente consulta o cardápio e escolhe produtos disponíveis com preço vigente | F6 — Cardápio |
| 9 | Gestor acompanha necessidades de compra e seleciona fornecedor | F7 — Compras |
| 10 | Gestor formaliza a compra e registra recebimento de insumos | F7 — Compras |
| 11 | Cliente aplica cupom e confere o total do pedido | Abner (Funcionalidade 10) |
| 12 | Cliente retira o pedido com senha na unidade | Felipe (Funcionalidade 14) |
| 13 | Cliente avalia o pedido concluído | Felipe (Funcionalidade 12) |
| 14 | Gestor acompanha as vendas e guarda relatórios | Felipe (Funcionalidade 13) |

A etapa 2 é a fila de preparo da F11: o pedido chega com prazo prometido, espera na fila e é preparado
estação por estação até a conclusão. A etapa 11 acontece dentro da etapa 1, no momento do envio. Rafael também mantém
os cadastros de unidades (F3) e funcionários (F5), que alimentam essa jornada.

## 3. Atores

| Ator | Histórias |
| --- | --- |
| **Cliente** | Monta, envia, acompanha e cancela o próprio pedido antes do preparo |
| **Administrador da rede** | Mantém unidades, incluindo pausa e retomada |
| **Gestor da unidade** | Cadastros, movimentações de estoque e despacho |
| **Atendente ou cozinheiro** | Inicia o preparo, conclui, cancela ou recusa o pedido. As histórias de baixa automática e de devolução decorrem da ação dele |
| **Entregador** | Execução da entrega: retirada, entrega e falha |
| **Sistema** | Regras automáticas (consumo, taxa e escolha do entregador, preço vigente, disponibilidade, sugestão de compra e escolha de fornecedor), expressas como história porque o usuário se beneficia do resultado |
| **Administrador da rede** | Mantém produtos e categorias do cardápio (F6) |
| **Gestor da unidade** | Habilita produtos, define preços, mantém fornecedores e catálogo e confirma ordens de compra (F6/F7) |
| **Cliente** | Consulta o cardápio publicado, seus preços e a disponibilidade dos produtos (F6) |
| **Cliente** | Aplica cupom, confere subtotal, desconto, taxa estimada e total, e cancela com motivo enquanto o pedido está enviado (F10) |
| **Gestor da unidade** | Mantém cupons, estações de preparo e a configuração de preparo dos produtos, cancela pedidos e acompanha atrasos e alertas (F10/F11) |
| **Atendente ou cozinheiro** | Inicia o preparo pela fila e marca os itens prontos na sua estação (F11) |

---

# 4. Mapa da Funcionalidade 1: Estoque

| Épico (backbone) | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| **Cadastrar** | ES-01 Insumo · ES-02 Ficha técnica | |
| **Receber** | ES-03 Entrada por compra | |
| **Consumir** | ES-04 Baixa automática | ES-05 Devolução ao cancelar |
| **Repor** | | ES-06 Ponto de pedido · ES-07 Insumos a repor |

**Entrega 1** entrega o ciclo: cadastrar o insumo e a ficha técnica, receber por compra e consumir
automaticamente na venda.
**Entrega 2** cobre a correção e a reposição: devolver o que volta quando o preparo é cancelado e
saber quando comprar.

## 5. Catálogo da Funcionalidade 1

| ID | História | Ator | Regra | Entrega |
| --- | --- | --- | --- | --- |
| ES-01 | Como gestor da unidade, quero cadastrar, editar, desativar e reativar insumos com unidade de medida, estoque mínimo e prazo de entrega, para manter o catálogo correto. | gestor | RN 1 | 1 |
| ES-02 | Como gestor da unidade, quero manter a ficha técnica de cada produto da minha unidade, informando os insumos e as quantidades consumidas, para que a baixa por venda seja automática. | gestor | RN 2 | 1 |
| ES-03 | Como gestor da unidade, quero registrar a entrada de insumos por compra, com quantidade e custo unitário, para que o saldo fique atualizado. | gestor | RN 3 | 1 |
| ES-04 | Como gestor da unidade, quero que o consumo dos insumos seja lançado automaticamente quando o preparo de um pedido começar, para não vender o que não tenho. | sistema | RN 4 | 1 |
| ES-05 | Como gestor da unidade, quero que os insumos voltem ao estoque quando um preparo for cancelado, para não perder o que não foi consumido. | sistema | RN 5 | 2 |
| ES-06 | Como gestor da unidade, quero que o sistema calcule o ponto de pedido a partir do consumo médio e do prazo de entrega, para saber quando comprar. | sistema | RN 6 | 2 |
| ES-07 | Como gestor da unidade, quero ver a lista de insumos a repor com saldo e ponto de pedido, para agir antes de faltar. | gestor | RN 6 | 2 |

---

# 6. Mapa da Funcionalidade 2: Entregas

| Épico (backbone) | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| **Cadastrar** | EN-01 Entregador · EN-02 Zona | |
| **Despachar** | EN-03 Taxa pela zona · EN-04 Entregador elegível · EN-05 Fila de despacho | |
| **Acompanhar** | | EN-06 Retirada e em rota · EN-07 Entrega confirmada · EN-08 Falha com motivo · EN-09 Nova tentativa |

**Entrega 1** já despacha de verdade: cadastra quem entrega, calcula a taxa e escolhe o entregador.
**Entrega 2** acompanha o deslocamento e fecha os desfechos.

## 7. Catálogo da Funcionalidade 2

| ID | História | Ator | Regra | Entrega |
| --- | --- | --- | --- | --- |
| EN-01 | Como gestor da unidade, quero cadastrar, editar, desativar e reativar entregadores com zonas atendidas e carga máxima, para controlar quem pode receber entregas. | gestor | RN 1 | 1 |
| EN-02 | Como gestor da unidade, quero manter as zonas de entrega com centro, raio, valor base, raio gratuito, valor por quilômetro, teto e valor mínimo de pedido, para que a taxa saia do cadastro e não de conta manual. | gestor | RN 2 | 1 |
| EN-03 | Como gestor da unidade, quero que a taxa de entrega seja calculada pela zona do endereço e gravada no despacho, para cobrar sempre o mesmo valor pelo mesmo destino. | sistema | RN 3 | 1 |
| EN-04 | Como gestor da unidade, quero que o pedido pronto seja despachado para o entregador elegível de menor carga, para não sobrecarregar um entregador enquanto outro está livre. | sistema | RN 4 | 1 |
| EN-05 | Como gestor da unidade, quero ver a fila de despacho com zona, tempo de espera e motivo de estar na fila, para saber o que está travado. | gestor | RN 4 | 1 |
| EN-06 | Como entregador, quero registrar a retirada e o início do deslocamento, para que a unidade e o cliente acompanhem. | entregador | RN 5 | 2 |
| EN-07 | Como entregador, quero registrar a entrega informando o nome do recebedor, para que a entrega fique comprovada. | entregador | RN 5 | 2 |
| EN-08 | Como entregador, quero registrar uma falha escolhendo o motivo, para explicar por que a entrega não foi feita. | entregador | RN 6 | 2 |
| EN-09 | Como gestor da unidade, quero que o pedido volte à fila quando houver falha, com apenas uma nova tentativa, para que não fique em laço. | sistema | RN 6 | 2 |

---

## 8. Rastreabilidade

| Regra | Histórias |
| --- | --- |
| F1 RN 1 | ES-01 |
| F1 RN 2 | ES-02 |
| F1 RN 3 | ES-03 |
| F1 RN 4 | ES-04 |
| F1 RN 5 | ES-05 |
| F1 RN 6 | ES-06, ES-07 |
| F2 RN 1 | EN-01 |
| F2 RN 2 | EN-02 |
| F2 RN 3 | EN-03 |
| F2 RN 4 | EN-04, EN-05 |
| F2 RN 5 | EN-06, EN-07 |
| F2 RN 6 | EN-08, EN-09 |
| F3 RN 1 | UN-01 |
| F3 RN 2 | UN-02 |
| F3 RN 3 | UN-03 |
| F3 RN 4 | UN-04 |
| F4 RN 1 | PE-01 |
| F4 RN 2 | PE-02 |
| F4 RN 3 | PE-03 |
| F4 RN 4 | PE-04 |
| F4 RN 5 | PE-05 |
| F4 RN 6 | PE-06 |
| F5 RN 1 | FU-01 |
| F5 RN 2 | FU-02 |
| F5 RN 3 | FU-03 |
| F5 RN 4 | FU-04 |
| F6 RN 1 | CA-01 |
| F6 RN 2 | CA-02 |
| F6 RN 3 | CA-03 |
| F6 RN 4 | CA-04 |
| F6 RN 5 | CA-05 |
| F6 RN 6 | CA-06 |
| F7 RN 1 | CP-01 |
| F7 RN 2 | CP-02 |
| F7 RN 3 | CP-03 |
| F7 RN 4 | CP-04 |
| F7 RN 5 | CP-05 |
| F7 RN 6 | CP-06 |
| F10 RN 1 | CU-01 |
| F10 RN 2 | CU-02 |
| F10 RN 3 | CU-03 |
| F10 RN 4 | CU-04 |
| F10 RN 5 | CU-05 |
| F10 RN 6 | CU-06 |
| F11 RN 1 | CZ-01 |
| F11 RN 2 | CZ-02 |
| F11 RN 3 | CZ-03 |
| F11 RN 4 | CZ-04 |
| F11 RN 5 | CZ-05 |
| F11 RN 6 | CZ-06 |

Toda regra de negócio tem pelo menos uma história, e toda história aponta para uma regra.

## 9. Mapas das funcionalidades de Rafael

| Atividade | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| Preparar a operação | UN-01 Nome e manutenção; UN-02 Região; UN-03 Telefone; FU-01 Cadastro e edição; FU-02 Função; FU-03 Telefone | UN-04 Pausa e estados; FU-04 Desativação e reativação |
| Montar e enviar pedido | PE-01 Dados de entrega; PE-02 Itens; PE-03 Edição/descarte; PE-04 Seleção de unidade | |
| Acompanhar e cancelar | | PE-05 Histórico e estados; PE-06 Cancelamento |

Entrega 1 permite cadastrar a operação e enviar um pedido válido. Entrega 2 cobre disponibilidade,
manutenção dos estados e acompanhamento. Os cadastros de apoio não são etapas executadas pelo
cliente: os perfis permanecem separados.

| ID | História | Ator | Regra |
| --- | --- | --- | --- |
| UN-01 | Como administrador da rede, quero cadastrar, consultar e editar unidades, para manter seus dados corretos. | administrador | F3 RN 1 |
| UN-02 | Como administrador da rede, quero informar a região de atendimento da unidade, para encaminhar pedidos ao destino correto. | administrador | F3 RN 2 |
| UN-03 | Como administrador da rede, quero manter um telefone opcional válido, para contato com a unidade. | administrador | F3 RN 3 |
| UN-04 | Como administrador da rede, quero desativar, reativar, pausar e retomar unidades, para controlar novos recebimentos sem perder os cadastros. | administrador | F3 RN 4 |
| PE-01 | Como cliente, quero informar meus dados e conferir a região sugerida pelo endereço ou CEP, para enviar um pedido para a região certa. | cliente | F4 RN 1 |
| PE-02 | Como cliente, quero adicionar, alterar e remover itens, para montar o que desejo pedir. | cliente | F4 RN 2 |
| PE-03 | Como cliente, quero editar ou descartar um rascunho antes de enviar, para corrigir ou desistir da montagem. | cliente | F4 RN 3 |
| PE-04 | Como cliente, quero enviar os produtos escolhidos a uma unidade disponível que atenda minha região, ou saber por que o pedido não pode ser recebido. | cliente | F4 RN 4 |
| PE-05 | Como cliente, quero ver os itens, o estado e o motivo de recusa dos meus pedidos, para acompanhar o que acontece após o envio. | cliente | F4 RN 5 |
| PE-06 | Como cliente, quero cancelar enquanto o preparo não começou, para desistir sem consumo de insumos. | cliente | F4 RN 6 |
| FU-01 | Como gestor, quero cadastrar, consultar e editar funcionários da minha unidade, para manter os dados da equipe. | gestor | F5 RN 1 |
| FU-02 | Como gestor, quero definir a função na unidade, para distinguir suas responsabilidades. | gestor | F5 RN 2 |
| FU-03 | Como gestor, quero manter um telefone opcional válido do funcionário, para contato. | gestor | F5 RN 3 |
| FU-04 | Como gestor, quero desativar e reativar funcionários sem apagar dados, para manter o cadastro ao longo do tempo. | gestor | F5 RN 4 |

Os protótipos e seus cenários estão mapeados em [ATENDIMENTO.md](prototipos/ATENDIMENTO.md).
A [rastreabilidade de F3–F5](entrega/rastreabilidade-f3-f5.md) liga as histórias
às regras, aos cenários Cucumber, ao código e às telas da aplicação.

---

# 10. Mapa da Funcionalidade 6: Cardápio

| Épico (backbone) | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| **Manter catálogo** | CA-01 Produto · CA-02 Categoria | |
| **Preparar venda na unidade** | CA-03 Habilitação do produto | |
| **Definir preço e disponibilidade** | | CA-04 Preço vigente · CA-05 Disponibilidade calculada |
| **Publicar cardápio** | | CA-06 Cardápio publicado |

**Entrega 1** mantém produtos e categorias e permite habilitar um produto com os dados operacionais exigidos. **Entrega 2** resolve preço por período, calcula a disponibilidade a partir da ficha técnica e publica o cardápio da unidade para o cliente.

## 10.1 Catálogo da Funcionalidade 6

| ID | História | Ator | Regra | Entrega |
| --- | --- | --- | --- | --- |
| CA-01 | Como administrador da rede, quero cadastrar, pesquisar, editar, desativar e reativar produtos com nome, categoria, descrição opcional e preço base, para manter o catálogo de produtos válido. | administrador da rede | F6 RN 1 | 1 |
| CA-02 | Como administrador da rede, quero manter categorias com nome e ordem de exibição, para organizar os produtos do cardápio. | administrador da rede | F6 RN 2 | 1 |
| CA-03 | Como gestor da unidade, quero habilitar ou desabilitar produtos ativos para venda na minha unidade, exigindo ficha técnica e configuração de preparo, para controlar o que a unidade oferece. | gestor da unidade | F6 RN 3 | 1 |
| CA-04 | Como gestor da unidade, quero definir preços próprios por período de vigência, sem sobreposições, para que cada pedido registre o preço válido no momento da criação. | gestor da unidade | F6 RN 4 | 2 |
| CA-05 | Como gestor da unidade, quero consultar quantas porções cada produto permite preparar com o saldo atual e se está disponível, para evitar oferecer produto sem insumos. | sistema | F6 RN 5 | 2 |
| CA-06 | Como cliente, quero consultar o cardápio da unidade com produtos habilitados, categorias ordenadas, preço vigente e disponibilidade, para escolher apenas produtos que podem ser pedidos. | cliente | F6 RN 6 | 2 |

**Protótipos:** [Preços](prototipos/cardapio/precos.html), [formulário de preço](prototipos/cardapio/precos-formulario.html), [sobreposição](prototipos/cardapio/precos-sobreposicao.html), [período iniciado](prototipos/cardapio/precos-periodo-iniciado.html), [período encerrado](prototipos/cardapio/precos-encerrado.html), [disponibilidade](prototipos/cardapio/disponibilidade.html), [sem saldo](prototipos/cardapio/disponibilidade-sem-saldo.html) e [insumo inativo](prototipos/cardapio/disponibilidade-insumo-inativo.html). Ver também o [mapa geral](prototipos/index.html).

---

# 11. Mapa da Funcionalidade 7: Compras

| Épico (backbone) | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| **Manter fornecedores** | CP-01 Cadastro de fornecedor | |
| **Manter catálogo de fornecimento** | CP-02 Catálogo do fornecedor | |
| **Planejar a reposição** | | CP-03 Sugestão de quantidade · CP-04 Escolha do fornecedor |
| **Formalizar e receber compra** | | CP-05 Ordem de compra e estados · CP-06 Recebimento e entrada no estoque |

**Entrega 1** mantém fornecedores e os itens do catálogo com preço, quantidade mínima e prazo. **Entrega 2** calcula a quantidade a comprar, compara fornecedores, permite formalizar a ordem e registrar recebimentos parciais ou completos que alimentam o estoque.

## 11.1 Catálogo da Funcionalidade 7

| ID | História | Ator | Regra | Entrega |
| --- | --- | --- | --- | --- |
| CP-01 | Como gestor da unidade, quero cadastrar, consultar, editar, desativar e reativar fornecedores com identificação e contato válidos, preservando o histórico, para comprar de fornecedores habilitados. | gestor da unidade | F7 RN 1 | 1 |
| CP-02 | Como gestor da unidade, quero manter o catálogo de cada fornecedor com insumo, preço unitário, quantidade mínima e prazo, para conhecer as condições de compra. | gestor da unidade | F7 RN 2 | 1 |
| CP-03 | Como gestor da unidade, quero ver a quantidade sugerida para cada insumo ativo a repor, considerando cobertura, saldo, consumo e ordens abertas, para planejar a compra sem criar uma ordem automaticamente. | gestor da unidade | F7 RN 3 | 2 |
| CP-04 | Como gestor da unidade, quero que o sistema compare os fornecedores por custo total, prazo e desempate definido, sinalizando atraso quando necessário, para escolher a opção mais vantajosa. | sistema | F7 RN 4 | 2 |
| CP-05 | Como gestor da unidade, quero criar e acompanhar uma ordem de compra com transições válidas e preço unitário registrado, para formalizar a compra e manter seu histórico. | gestor da unidade | F7 RN 5 | 2 |
| CP-06 | Como gestor da unidade, quero registrar recebimentos parciais ou totais por item, atualizando a ordem e gerando entradas no estoque, para manter saldo e custo coerentes com a compra. | gestor da unidade | F7 RN 6 | 2 |

**Protótipos:** [Fornecedores](prototipos/compras/fornecedores.html), [fornecedor escolhido](prototipos/compras/fornecedor-escolhido.html), [empate](prototipos/compras/fornecedor-empate.html), [atraso previsto](prototipos/compras/fornecedor-atraso.html), [sem fornecedor](prototipos/compras/sem-fornecedor.html), [sugestões](prototipos/compras/sugestoes.html), [sugestão calculada](prototipos/compras/sugestao-calculada.html) e [sem necessidade](prototipos/compras/sugestoes-sem-necessidade.html). Ver também o [mapa geral](prototipos/index.html).

---

# 12. Mapa da Funcionalidade 10: Cupom e total do pedido

| Épico (backbone) | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| **Montar e enviar** | CU-02 Montagem do pedido · CU-04 Desconto e total | |
| **Acompanhar** | CU-05 Estados do pedido | CU-06 Cancelamento e liberação do cupom |
| **Promover** | | CU-01 Cadastro de cupom · CU-03 Validação do cupom |

**Entrega 1** cria o pedido com os preços do momento, a modalidade e o total com a taxa estimada, e registra
os estados com data e hora. **Entrega 2** traz os cupons: o cadastro, a validação com o motivo da recusa e a
liberação do uso quando o pedido não chega a ser produzido.

## 12.1 Catálogo da Funcionalidade 10

| ID | História | Ator | Regra | Entrega |
| --- | --- | --- | --- | --- |
| CU-01 | Como gestor da unidade, quero cadastrar, editar, desativar e reativar cupons com tipo, valor, validade, valor mínimo, limites de uso e unidades, para controlar as promoções sem perder o histórico de usos. | gestor da unidade | F10 RN 1 | 2 |
| CU-02 | Como cliente, quero montar o pedido com os produtos da unidade e escolher entrega ou retirada, com o preço do momento gravado, para saber exatamente o que estou pagando. | cliente | F10 RN 2 | 1 |
| CU-03 | Como cliente, quero informar um cupom e saber na hora se ele vale ou por que foi recusado, para decidir se sigo sem desconto. | cliente | F10 RN 3 | 2 |
| CU-04 | Como cliente, quero ver subtotal, desconto, taxa estimada e total antes de confirmar, para conferir o valor do pedido, inclusive quando o desconto faz perder a isenção da taxa. | cliente | F10 RN 4 | 1 |
| CU-05 | Como gestor da unidade, quero acompanhar os pedidos por estado, com data e hora de cada transição, para saber onde cada pedido está e por que foi recusado. | gestor da unidade | F10 RN 5 | 1 |
| CU-06 | Como cliente ou gestor da unidade, quero cancelar o pedido informando o motivo, e que o cupom volte a valer quando o pedido não foi produzido, para não perder o desconto. | cliente e gestor | F10 RN 6 | 2 |

**Protótipos:** [Cupons](prototipos/cupom/cupons.html), [Novo pedido](prototipos/cupom/novo-pedido.html), [Pedidos](prototipos/cupom/pedidos.html) e [Detalhe do pedido](prototipos/cupom/pedido-detalhe.html). Ver o [mapa de estados](prototipos/CUPOM-E-PREPARO.md).

---

# 13. Mapa da Funcionalidade 11: Fila de preparo e prazo prometido

| Épico (backbone) | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| **Preparar a cozinha** | CZ-01 Estações de preparo · CZ-02 Configuração de preparo | |
| **Receber e ordenar** | | CZ-03 Prazo prometido · CZ-04 Ordem da fila |
| **Preparar e concluir** | CZ-05 Início e conclusão | |
| **Acompanhar** | | CZ-06 Atraso e alerta |

**Entrega 1** já prepara de verdade: a cozinha tem estações, cada produto sabe onde é feito, e o pedido é
iniciado com a baixa de insumos e concluído item a item. **Entrega 2** promete o prazo, ordena a fila pelo
que é mais urgente e avisa o gestor quando o atraso passa do tolerável.

## 13.1 Catálogo da Funcionalidade 11

| ID | História | Ator | Regra | Entrega |
| --- | --- | --- | --- | --- |
| CZ-01 | Como gestor da unidade, quero cadastrar, desativar e reativar estações de preparo com capacidade, para representar a cozinha sem deixar itens sem quem os prepare. | gestor da unidade | F11 RN 1 | 1 |
| CZ-02 | Como gestor da unidade, quero definir a estação e o tempo de preparo de cada produto, para que o sistema saiba onde e em quanto tempo cada item é feito. | gestor da unidade | F11 RN 2 | 1 |
| CZ-03 | Como cliente, quero receber um prazo prometido calculado pela carga da cozinha, para saber quando o pedido fica pronto. | sistema | F11 RN 3 | 2 |
| CZ-04 | Como cozinheiro, quero ver a fila de preparo ordenada por atraso, folga, quantidade de itens e chegada, para preparar primeiro o que é mais urgente. | atendente ou cozinheiro | F11 RN 4 | 2 |
| CZ-05 | Como cozinheiro, quero iniciar o preparo, marcar os itens prontos na minha estação e concluir o pedido, para que ele siga para a entrega ou para a retirada. | atendente ou cozinheiro | F11 RN 5 | 1 |
| CZ-06 | Como gestor da unidade, quero ver os pedidos atrasados e receber um alerta quando o atraso passar de 15 minutos, com a estação mais carregada, para agir onde está o gargalo. | gestor da unidade | F11 RN 6 | 2 |

**Protótipos:** [Estações](prototipos/preparo/estacoes.html), [Preparo dos produtos](prototipos/preparo/produtos.html), [Fila de preparo](prototipos/preparo/fila.html) e [Painel do gestor](prototipos/preparo/painel.html). Ver o [mapa de estados](prototipos/CUPOM-E-PREPARO.md).

# 14. Mapa da Funcionalidade 12: Avaliação do pedido

| Épico (backbone) | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| **Avaliar o pedido** | AV-01 Pedido concluído · AV-02 Nota · AV-03 Uma por pedido · AV-04 Comentário | AV-05 Unidade e produtos |
| **Consultar as avaliações** | | AV-06 Consulta da unidade |

## 14.1 Catálogo da Funcionalidade 12

| ID | História | Ator | Regra |
| --- | --- | --- | --- |
| AV-01 | Como cliente, quero avaliar um pedido meu que já foi concluído, para dizer como foi a experiência. | cliente | F12 RN 1 |
| AV-02 | Como cliente, quero dar uma nota de 1 a 5, para resumir minha opinião. | cliente | F12 RN 2 |
| AV-03 | Como cliente, quero que o pedido tenha uma só avaliação e poder revê-la, para não duplicar nem perder o que escrevi. | cliente | F12 RN 3 |
| AV-04 | Como cliente, quero escrever um comentário opcional de até 500 caracteres, para explicar a nota. | cliente | F12 RN 4 |
| AV-05 | Como cliente, quero que a avaliação fique ligada à unidade e aos produtos do pedido, sem precisar escolhê-los. | sistema | F12 RN 5 |
| AV-06 | Como gestor da unidade, quero ver a média, a distribuição das notas e os comentários, com filtro por produto e sem identificar o cliente, para saber o que melhorar. | gestor da unidade | F12 RN 6 |

**Protótipos:** [Avaliação do pedido](prototipos/avaliacao/avaliacao.html).

# 15. Mapa da Funcionalidade 13: Painel de vendas e relatórios salvos

| Épico (backbone) | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| **Ver as vendas** | VE-01 Período e filtros · VE-02 Indicadores | VE-03 Comparação · VE-04 Ranking · VE-05 Dia da semana |
| **Guardar relatórios** | | VE-06 Salvar · VE-07 Listar, abrir e excluir |

## 15.1 Catálogo da Funcionalidade 13

| ID | História | Ator | Regra |
| --- | --- | --- | --- |
| VE-01 | Como gestor da unidade, quero escolher o período, a modalidade e o tamanho do ranking, para ver só o que me interessa. | gestor da unidade | F13 RN 1 |
| VE-02 | Como gestor da unidade, quero ver pedidos, receita líquida, ticket médio, itens e descontos do período. | gestor da unidade | F13 RN 2 |
| VE-03 | Como gestor da unidade, quero comparar com o período anterior, para saber se as vendas subiram ou caíram. | gestor da unidade | F13 RN 3 |
| VE-04 | Como gestor da unidade, quero o ranking de produtos com a participação de cada um, para ver o que mais vende. | gestor da unidade | F13 RN 4 |
| VE-05 | Como gestor da unidade, quero a média de vendas por dia da semana e o melhor dia, para planejar a equipe. | gestor da unidade | F13 RN 5 |
| VE-06 | Como gestor da unidade, quero salvar o painel como relatório com nome, para consultá-lo depois como estava. | gestor da unidade | F13 RN 6 |
| VE-07 | Como gestor da unidade, quero listar, abrir e excluir os relatórios salvos. | gestor da unidade | F13 RN 7 |

**Protótipos:** [Painel de vendas](prototipos/vendas/painel.html) e [Relatórios de vendas](prototipos/vendas/relatorios.html).

# 16. Mapa da Funcionalidade 14: Retirada do pedido com senha

| Épico (backbone) | Entrega 1 | Entrega 2 |
| --- | --- | --- |
| **Chamar o cliente** | RE-01 Senha · RE-02 Lista de chamada | |
| **Entregar ou remover** | RE-03 Entregar produto | RE-04 Prazo de retirada · RE-05 Remover produto |

## 16.1 Catálogo da Funcionalidade 14

| ID | História | Ator | Regra |
| --- | --- | --- | --- |
| RE-01 | Como cliente, quero receber uma senha ao enviar um pedido de retirada, para ser chamado na unidade. | sistema | F14 RN 1 |
| RE-02 | Como atendente, quero ver a lista de chamada com os pedidos prontos, do mais antigo para o mais recente. | atendente | F14 RN 2 |
| RE-03 | Como atendente, quero informar a senha e clicar em Entregar produto, para registrar a retirada. | atendente | F14 RN 3 |
| RE-04 | Como atendente, quero ver quais pedidos passaram de 30 minutos sem retirada, sem que nada seja cancelado. | atendente | F14 RN 4 |
| RE-05 | Como atendente, quero clicar em Remover produto para tirar da lista o pedido que não será retirado. | atendente | F14 RN 5 |

**Protótipos:** [Retirada de pedidos](prototipos/retirada/retirada.html) e [Meu pedido com senha](prototipos/retirada/meu-pedido-senha.html).
