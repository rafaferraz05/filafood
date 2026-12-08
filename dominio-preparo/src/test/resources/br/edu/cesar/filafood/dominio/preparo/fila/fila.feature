# language: pt

@f11-rn4
Funcionalidade: Ordem da fila de preparo
  A fila reúne os pedidos enviados. Primeiro vêm os atrasados, do mais atrasado para o menos; entre os
  demais, o de menor folga; em empate de folga, o pedido com menos itens; persistindo o empate, o
  recebido há mais tempo. A ordem é recalculada a cada consulta, e a fila de cada estação segue a
  ordem dos pedidos que têm item nela.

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
      | Vegetariano    | Chapa      | 7     |
      | Batata Frita   | Fritadeira | 6     |
      | Salada da Casa | Montagem   | 4     |

  Cenário: A fila das 19:30 do protótipo
    Dado os pedidos da unidade "Boa Viagem":
      | pedido | estado     | chegada | prazo | itens                          |
      | #3107  | enviado    | 19:00   | 19:41 | 1 Clássico, 1 Duplo            |
      | #3108  | enviado    | 19:10   | 19:12 | 1 Salada da Casa               |
      | #3109  | enviado    | 19:15   | 20:11 | 1 Vegetariano, 1 Batata Frita  |
      | #3110  | enviado    | 19:20   | 19:38 | 2 Batata Frita                 |
      | #3101  | em preparo | 18:55   | 18:59 | 2 Clássico                     |
    Quando a cozinha consulta a fila às "19:30"
    Então a fila de preparo é:
      | pedido | folga | atrasado |
      | #3108  | -18   | sim      |
      | #3110  | 8     | não      |
      | #3107  | 11    | não      |
      | #3109  | 41    | não      |

  Cenário: Os atrasados vêm primeiro, do mais atrasado para o menos
    Dado os pedidos da unidade "Boa Viagem":
      | pedido | estado  | chegada | prazo | itens            |
      | #3201  | enviado | 19:00   | 19:20 | 1 Clássico       |
      | #3202  | enviado | 19:05   | 19:10 | 1 Duplo          |
      | #3203  | enviado | 19:10   | 19:35 | 1 Salada da Casa |
    Quando a cozinha consulta a fila às "19:30"
    Então a ordem da fila é "#3202, #3201, #3203"

  Cenário: Em empate de folga, vem o pedido com menos itens
    Dado os pedidos da unidade "Boa Viagem":
      | pedido | estado  | chegada | prazo | itens                |
      | #3301  | enviado | 19:00   | 19:40 | 1 Clássico, 1 Duplo  |
      | #3302  | enviado | 19:05   | 19:40 | 3 Clássico           |
    Quando a cozinha consulta a fila às "19:30"
    Então a ordem da fila é "#3302, #3301"

  Cenário: Persistindo o empate, vem o pedido recebido há mais tempo
    Dado os pedidos da unidade "Boa Viagem":
      | pedido | estado  | chegada | prazo | itens      |
      | #3401  | enviado | 19:05   | 19:40 | 1 Clássico |
      | #3402  | enviado | 19:01   | 19:40 | 1 Duplo    |
    Quando a cozinha consulta a fila às "19:30"
    Então a ordem da fila é "#3402, #3401"

  Cenário: A fila da estação segue a mesma ordem, só com quem tem item nela
    Dado os pedidos da unidade "Boa Viagem":
      | pedido | estado  | chegada | prazo | itens                          |
      | #3107  | enviado | 19:00   | 19:41 | 1 Clássico, 1 Duplo            |
      | #3108  | enviado | 19:10   | 19:12 | 1 Salada da Casa               |
      | #3109  | enviado | 19:15   | 20:11 | 1 Vegetariano, 1 Batata Frita  |
      | #3110  | enviado | 19:20   | 19:38 | 2 Batata Frita                 |
    Quando a cozinha consulta a fila da "Fritadeira" às "19:30"
    Então a ordem da fila é "#3110, #3109"

  Cenário: A ordem é recalculada a cada consulta
    Dado os pedidos da unidade "Boa Viagem":
      | pedido | estado  | chegada | prazo | itens      |
      | #3501  | enviado | 19:00   | 19:30 | 1 Clássico |
    Quando a cozinha consulta a fila às "19:20"
    Então a fila de preparo é:
      | pedido | folga | atrasado |
      | #3501  | 10    | não      |
    Quando a cozinha consulta a fila às "19:45"
    Então a fila de preparo é:
      | pedido | folga | atrasado |
      | #3501  | -15   | sim      |
