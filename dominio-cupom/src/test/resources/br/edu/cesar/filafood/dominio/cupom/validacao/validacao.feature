# language: pt

@f10-rn3
Funcionalidade: Validação e aplicação do cupom
  O pedido aceita no máximo um cupom. O cupom é aceito quando todos os critérios valem, nesta ordem:
  ativo, validade, unidade, valor mínimo, limite total, limite por cliente e primeiro pedido. A recusa
  traz o motivo do primeiro critério violado e não grava uso. Hoje, nestes cenários, é 2026-10-20.

  Contexto:
    Dado os cupons da rede:
      | código    | tipo       | valor | desconto máximo | válido de  | válido até | valor mínimo | limite total | por cliente | unidades           | primeiro pedido | estado     |
      | BEMVINDO  | percentual | 10    | 15,00           | 2026-10-01 | 2026-12-31 | 30,00        | 500          | 1           | Boa Viagem, Centro | sim             | ativo      |
      | FILA10    | valor fixo | 10,00 |                 | 2026-10-01 | 2026-10-31 | 39,00        | 200          | 1           | Boa Viagem         | não             | ativo      |
      | CENTRO15  | percentual | 15    |                 | 2026-10-15 | 2026-11-15 | 50,00        | 100          | 2           | Centro             | não             | ativo      |
      | VERAO25   | percentual | 25    | 20,00           | 2026-01-01 | 2026-03-31 | 60,00        | 200          | 1           | Boa Viagem, Centro | não             | ativo      |
      | PRIMAVERA | valor fixo | 5,00  |                 | 2026-09-22 | 2026-12-21 | 25,00        | 100          | 3           | Boa Viagem         | não             | desativado |

  Cenário: Aceitar o cupom que cumpre todos os critérios
    Quando a cliente "Ana" envia o pedido "#3107" de 45,50 na unidade "Boa Viagem" com o cupom "FILA10"
    Então o cupom é aceito
    E o pedido "#3107" grava um uso do cupom "FILA10"

  Cenário: O código é conferido sem diferença de maiúsculas
    Quando a cliente "Ana" envia o pedido "#3107" de 45,50 na unidade "Boa Viagem" com o cupom " fila10 "
    Então o cupom é aceito

  Cenário: Conferir o cupom antes do envio não grava uso
    Quando a cliente "Ana" confere o cupom "FILA10" em um pedido de 45,50 na unidade "Boa Viagem"
    Então o cupom é aceito
    E nenhum uso do cupom é gravado

  Esquema do Cenário: Recusar pelo primeiro critério violado
    Dado <situação>
    Quando a cliente "Ana" envia o pedido "#3107" de <subtotal> na unidade "<unidade>" com o cupom "<cupom>"
    Então o cupom é recusado com "<motivo>"
    E nenhum uso do cupom é gravado para o pedido "#3107"

    Exemplos:
      | situação                                               | cupom     | subtotal | unidade    | motivo                                        |
      | nenhum pedido anterior da cliente "Ana"                | PRIMAVERA | 45,50    | Boa Viagem | o cupom está desativado                       |
      | nenhum pedido anterior da cliente "Ana"                | VERAO25   | 80,00    | Boa Viagem | o cupom está fora da validade                 |
      | nenhum pedido anterior da cliente "Ana"                | CENTRO15  | 80,00    | Boa Viagem | o cupom não vale nesta unidade                |
      | nenhum pedido anterior da cliente "Ana"                | FILA10    | 38,99    | Boa Viagem | o subtotal não atinge o valor mínimo do cupom |
      | o cupom "FILA10" com 200 usos de outros clientes       | FILA10    | 45,50    | Boa Viagem | o cupom atingiu o limite total de usos        |
      | a cliente "Ana" já usou o cupom "FILA10" 1 vez         | FILA10    | 45,50    | Boa Viagem | o cliente atingiu o limite de usos deste cupom |
      | o pedido anterior "#2988" da cliente "Ana" "concluído" | BEMVINDO  | 45,50    | Boa Viagem | o cupom vale apenas para o primeiro pedido    |

  Cenário: A recusa traz só o primeiro critério violado
    Quando a cliente "Ana" envia o pedido "#3107" de 10,00 na unidade "Pina" com o cupom "VERAO25"
    Então o cupom é recusado com "o cupom está fora da validade"

  Esquema do Cenário: Pedido anterior recusado ou cancelado não conta como primeiro pedido
    Dado o pedido anterior "#2988" da cliente "Ana" "<estado>"
    Quando a cliente "Ana" envia o pedido "#3107" de 45,50 na unidade "Boa Viagem" com o cupom "BEMVINDO"
    Então o cupom é aceito

    Exemplos:
      | estado    |
      | recusado  |
      | cancelado |

  Cenário: Uso liberado deixa de contar no limite
    Dado a cliente "Ana" já usou o cupom "FILA10" 1 vez
    E o uso do cupom da cliente "Ana" foi liberado
    Quando a cliente "Ana" envia o pedido "#3107" de 45,50 na unidade "Boa Viagem" com o cupom "FILA10"
    Então o cupom é aceito

  Cenário: Código que não existe é recusado
    Quando a cliente "Ana" envia o pedido "#3107" de 45,50 na unidade "Boa Viagem" com o cupom "NATAL50"
    Então o cupom é recusado com "cupom não encontrado"

  Cenário: O pedido aceita no máximo um cupom
    Dado a cliente "Ana" enviou o pedido "#3107" de 45,50 na unidade "Boa Viagem" com o cupom "FILA10"
    Quando a cliente "Ana" envia o pedido "#3107" de 45,50 na unidade "Boa Viagem" com o cupom "BEMVINDO"
    Então o cupom é recusado com "o pedido aceita no máximo um cupom"
    E o pedido "#3107" grava um uso do cupom "FILA10"
