# language: pt

@f10-rn6
Funcionalidade: Cancelamento do pedido e liberação do cupom
  Cancelar exige motivo. O cliente cancela apenas pedido enviado. Pedido em preparo só é cancelado
  pelo gestor e devolve o estoque. Pedido recusado ou cancelado antes de concluído libera o uso do
  cupom, que deixa de contar nos limites. Pedido cancelado depois de concluído mantém o uso consumido.
  Hoje, nestes cenários, é 2026-10-20.

  Contexto:
    Dado os cupons da rede:
      | código   | tipo       | valor | desconto máximo | válido de  | válido até | valor mínimo | limite total | por cliente | unidades           | primeiro pedido | estado |
      | BEMVINDO | percentual | 10    | 15,00           | 2026-10-01 | 2026-12-31 | 30,00        | 500          | 1           | Boa Viagem, Centro | sim             | ativo  |
      | FILA10   | valor fixo | 10,00 |                 | 2026-10-01 | 2026-10-31 | 39,00        | 200          | 1           | Boa Viagem         | não             | ativo  |

  Cenário: A cliente cancela o pedido enviado e o cupom volta a valer
    Dado o pedido "#3107" da cliente "Ana" enviado com o cupom "FILA10"
    Quando a cliente cancela o pedido por "mudei de ideia"
    Então o pedido fica "cancelado"
    E o uso do cupom do pedido "#3107" é liberado
    E o cupom "FILA10" tem 0 usos
    E o estoque não é devolvido

  Cenário: Com o uso liberado, a cliente pode aplicar o cupom de novo
    Dado o pedido "#3107" da cliente "Ana" enviado com o cupom "FILA10"
    E a cliente cancela o pedido por "mudei de ideia"
    Quando a cliente "Ana" envia o pedido "#3111" de 45,50 na unidade "Boa Viagem" com o cupom "FILA10"
    Então o cupom é aceito

  Cenário: A cliente não cancela o pedido em preparo
    Dado o pedido "#3106" da cliente "Fernanda" enviado com o cupom "BEMVINDO"
    E a cozinha iniciou o preparo
    Quando a cliente cancela o pedido por "demorou"
    Então o cancelamento é recusado com "o cliente só pode cancelar pedido enviado antes do preparo"
    E o pedido fica "em preparo"
    E o cupom "BEMVINDO" tem 1 uso

  Cenário: O gestor cancela o pedido em preparo, devolve o estoque e libera o cupom
    Dado o pedido "#3106" da cliente "Fernanda" enviado com o cupom "BEMVINDO"
    E a cozinha iniciou o preparo
    Quando o gestor cancela o pedido por "cliente pediu para cancelar"
    Então o pedido fica "cancelado"
    E o estoque da baixa é devolvido
    E o uso do cupom do pedido "#3106" é liberado

  Cenário: Cancelar exige o motivo
    Dado o pedido "#3106" da cliente "Fernanda" enviado com o cupom "BEMVINDO"
    E a cozinha iniciou o preparo
    Quando o gestor cancela o pedido por ""
    Então o cancelamento é recusado com "informe o motivo do cancelamento"
    E o pedido fica "em preparo"
    E o cupom "BEMVINDO" tem 1 uso

  Cenário: A recusa por falta de saldo libera o uso do cupom
    Dado o pedido "#3108" da cliente "Bruno" enviado com o cupom "FILA10"
    Quando a cozinha recusa o pedido por "falta de saldo do insumo Alface"
    Então o pedido fica "recusado"
    E o uso do cupom do pedido "#3108" é liberado

  Cenário: O gestor não cancela o pedido concluído
    Dado o pedido "#3105" da cliente "Carla" enviado com o cupom "FILA10"
    E a cozinha iniciou o preparo
    E a cozinha concluiu o pedido
    Quando o gestor cancela o pedido por "cliente desistiu"
    Então o cancelamento é recusado com "pedido concluído só é cancelado pelo desfecho da entrega"
    E o cupom "FILA10" tem 1 uso

  Cenário: Cancelado depois de concluído, o pedido mantém o uso consumido
    Dado o pedido "#3105" da cliente "Carla" enviado com o cupom "FILA10"
    E a cozinha iniciou o preparo
    E a cozinha concluiu o pedido
    Quando a entrega cancela o pedido por "segunda falha na entrega"
    Então o pedido fica "cancelado"
    E o uso do cupom do pedido "#3105" continua ativo
    E o cupom "FILA10" tem 1 uso

  Cenário: Pedido sem cupom é cancelado sem liberar nada
    Dado o pedido "#3109" da cliente "Diego" enviado sem cupom
    Quando a cliente cancela o pedido por "pedi errado"
    Então o pedido fica "cancelado"
    E nenhum uso do cupom é gravado para o pedido "#3109"
