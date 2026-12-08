# language: pt

@f11-rn6
Funcionalidade: Atraso e alerta ao gestor
  O pedido está atrasado quando está enviado ou em preparo e a hora atual passou do prazo prometido.
  Quando o atraso passa de 15 minutos, o sistema grava um alerta para o gestor, uma única vez por
  pedido, com a estação de maior carga no momento. Pedido concluído ou cancelado deixa de gerar
  alerta. A hora real de conclusão é guardada para comparar com o prazo prometido.

  Contexto:
    Dado as estações da unidade "Boa Viagem":
      | estação    | capacidade | estado |
      | Chapa      | 4          | ativa  |
      | Fritadeira | 2          | ativa  |
      | Montagem   | 2          | ativa  |
    E a configuração de preparo da unidade "Boa Viagem":
      | produto        | estação    | tempo |
      | Clássico       | Chapa      | 8     |
      | Duplo          | Chapa      | 10    |
      | Batata Frita   | Fritadeira | 6     |
      | Salada da Casa | Montagem   | 4     |
    E os pedidos da unidade "Boa Viagem":
      | pedido | estado     | chegada | prazo | itens                   |
      | #3101  | em preparo | 18:55   | 18:59 | 2 Clássico              |
      | #3108  | enviado    | 19:10   | 19:12 | 1 Salada da Casa        |
      | #3106  | em preparo | 19:05   | 19:19 | 2 Duplo, 1 Batata Frita |
      | #3107  | enviado    | 19:00   | 19:41 | 1 Clássico, 1 Duplo     |

  Cenário: Pedidos atrasados e o tamanho do atraso
    Quando o gestor consulta os atrasos às "19:30"
    Então os pedidos atrasados são:
      | pedido | atraso |
      | #3101  | 31     |
      | #3108  | 18     |
      | #3106  | 11     |

  Cenário: O alerta sai quando o atraso passa de 15 minutos, com a estação de maior carga
    Quando o sistema vigia os atrasos às "19:30"
    Então são gravados os alertas:
      | pedido | atraso | estação de maior carga | carga |
      | #3101  | 31     | Chapa                  | 54    |
      | #3108  | 18     | Chapa                  | 54    |

  Cenário: Atraso de até 15 minutos não gera alerta
    Quando o sistema vigia os atrasos às "19:34"
    Então não há alerta para o "#3106"

  Cenário: O alerta é gravado uma única vez por pedido
    Quando o sistema vigia os atrasos às "19:30"
    E o sistema vigia os atrasos às "19:45"
    Então há 1 alerta para o "#3108"
    E há 1 alerta para o "#3106"

  Cenário: A estação de maior carga é a da unidade inteira
    Quando o sistema vigia os atrasos às "19:30"
    Então o alerta do "#3108" aponta a "Chapa", mesmo sem item do pedido nela

  Cenário: Pedido concluído deixa de gerar alerta
    Dado a "Chapa" marcou pronto o item "Clássico" do "#3101" às "19:15"
    Quando o sistema vigia os atrasos às "19:30"
    Então não há alerta para o "#3101"

  Cenário: Pedido cancelado deixa de gerar alerta
    Dado o "#3108" foi cancelado
    Quando o sistema vigia os atrasos às "19:30"
    Então não há alerta para o "#3108"

  Cenário: A hora real da conclusão é guardada para comparar com o prazo
    Dado a "Chapa" marcou pronto o item "Clássico" do "#3101" às "19:08"
    Então o "#3101" foi concluído 9 minutos depois do prazo prometido
