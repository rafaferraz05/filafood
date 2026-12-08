# language: pt

@f10-rn4
Funcionalidade: Cálculo do desconto e do total
  O desconto percentual é o subtotal vezes o percentual dividido por 100; o de valor fixo é o próprio
  valor do cupom. O desconto é limitado ao desconto máximo, nunca passa do subtotal e é arredondado ao
  centavo, com metade para cima. O valor do pedido é o subtotal menos o desconto. Na entrega, o total
  soma a taxa estimada sobre o valor do pedido já com desconto; o total final usa a taxa do despacho.

  Contexto:
    Dado os cupons da rede:
      | código   | tipo       | valor | desconto máximo | válido de  | válido até | valor mínimo | limite total | por cliente | unidades           | primeiro pedido | estado |
      | BEMVINDO | percentual | 10    | 15,00           | 2026-10-01 | 2026-12-31 | 30,00        | 500          | 1           | Boa Viagem, Centro | sim             | ativo  |
      | FILA10   | valor fixo | 10,00 |                 | 2026-10-01 | 2026-10-31 | 39,00        | 200          | 1           | Boa Viagem         | não             | ativo  |
      | CENTRO15 | percentual | 15    |                 | 2026-10-15 | 2026-11-15 | 50,00        | 100          | 2           | Centro             | não             | ativo  |
      | MEGA50   | valor fixo | 50,00 |                 | 2026-10-01 | 2026-12-31 | 0,00         | 10           | 1           | Boa Viagem         | não             | ativo  |
    E a zona do endereço cobra 6,00 de taxa e isenta pedidos acima de 40,00

  Cenário: Sem cupom, o pedido acima do mínimo da zona fica isento da taxa
    Quando o sistema calcula o total de um pedido de entrega com subtotal 45,50 sem cupom
    Então os valores do pedido são subtotal 45,50, desconto 0,00, valor do pedido 45,50, taxa 0,00 e total 45,50

  Cenário: O cupom de valor fixo faz o pedido perder a isenção da taxa
    Quando o sistema calcula o total de um pedido de entrega com subtotal 45,50 e o cupom "FILA10"
    Então os valores do pedido são subtotal 45,50, desconto 10,00, valor do pedido 35,50, taxa 6,00 e total 41,50

  Cenário: Desconto percentual sobre o subtotal
    Quando o sistema calcula o total de um pedido de entrega com subtotal 60,00 e o cupom "CENTRO15"
    Então os valores do pedido são subtotal 60,00, desconto 9,00, valor do pedido 51,00, taxa 0,00 e total 51,00

  Cenário: O desconto percentual é limitado ao desconto máximo
    Quando o sistema calcula o total de um pedido de entrega com subtotal 200,00 e o cupom "BEMVINDO"
    Então o desconto é 15,00

  Cenário: O desconto de valor fixo nunca passa do subtotal
    Quando o sistema calcula o total de um pedido de entrega com subtotal 45,50 e o cupom "MEGA50"
    Então os valores do pedido são subtotal 45,50, desconto 45,50, valor do pedido 0,00, taxa 6,00 e total 6,00

  Cenário: O desconto é arredondado ao centavo, com metade para cima
    Quando o sistema calcula o total de um pedido de entrega com subtotal 45,50 e o cupom "CENTRO15"
    Então o desconto é 6,83

  Cenário: Na retirada não há taxa
    Quando o sistema calcula o total de um pedido de retirada com subtotal 45,50 e o cupom "FILA10"
    Então os valores do pedido são subtotal 45,50, desconto 10,00, valor do pedido 35,50, taxa 0,00 e total 35,50

  Cenário: O total final usa a taxa gravada no despacho
    Dado o sistema calculou o total de um pedido de entrega com subtotal 45,50 e o cupom "FILA10"
    Quando a entrega grava a taxa 7,20 no despacho
    Então o total final é 42,70
    E o valor do pedido continua 35,50
