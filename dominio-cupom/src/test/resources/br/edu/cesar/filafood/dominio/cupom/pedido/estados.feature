# language: pt

@f10-rn5
Funcionalidade: Estados do pedido
  Os estados do pedido são enviado, em preparo, concluído, recusado e cancelado. A sequência normal é
  enviado, em preparo e concluído. A recusa ocorre na passagem para em preparo. Não se pula etapa nem
  se altera pedido recusado ou cancelado. Toda transição grava data e hora. Pedido concluído só
  assume o estado cancelado, e apenas pelo desfecho da entrega.

  Cenário: A sequência normal grava a data e a hora de cada transição
    Dado o pedido "#3107" enviado em "2026-10-20" às "19:00"
    Quando a cozinha inicia o preparo às "19:10"
    E a cozinha conclui o pedido às "19:35"
    Então o pedido fica "concluído"
    E o histórico do pedido é:
      | estado     | hora  |
      | enviado    | 19:00 |
      | em preparo | 19:10 |
      | concluído  | 19:35 |

  Cenário: Não se pula a etapa do preparo
    Dado o pedido "#3107" enviado em "2026-10-20" às "19:00"
    Quando a cozinha conclui o pedido às "19:20"
    Então a transição é recusada com "não é permitido pular etapa do pedido"
    E o pedido fica "enviado"

  Cenário: O pedido não volta de etapa
    Dado o pedido "#3107" em preparo desde "2026-10-20" às "19:10"
    Quando a cozinha inicia o preparo às "19:15"
    Então a transição é recusada com "o pedido não volta de etapa"

  Cenário: A recusa ocorre na passagem para em preparo, com o motivo
    Dado o pedido "#3108" enviado em "2026-10-20" às "18:58"
    Quando a cozinha recusa o pedido às "19:30" por "falta de saldo do insumo Alface"
    Então o pedido fica "recusado"
    E o histórico do pedido termina em "recusado" às "19:30" com o motivo "falta de saldo do insumo Alface"

  Cenário: Pedido em preparo não é mais recusado
    Dado o pedido "#3107" em preparo desde "2026-10-20" às "19:10"
    Quando a cozinha recusa o pedido às "19:20" por "falta de saldo do insumo Alface"
    Então a transição é recusada com "a recusa só ocorre ao iniciar o preparo"

  Esquema do Cenário: Pedido recusado ou cancelado não é alterado
    Dado o pedido "#3105" "<estado>" em "2026-10-20" às "19:00"
    Quando a cozinha inicia o preparo às "19:10"
    Então a transição é recusada com "pedido recusado ou cancelado não pode ser alterado"
    E o pedido fica "<estado>"

    Exemplos:
      | estado    |
      | recusado  |
      | cancelado |

  Cenário: Pedido concluído não é cancelado pelo gestor
    Dado o pedido "#3105" concluído em "2026-10-20" às "19:25"
    Quando o gestor cancela o pedido às "19:40" por "cliente desistiu"
    Então a transição é recusada com "pedido concluído só é cancelado pelo desfecho da entrega"
    E o pedido fica "concluído"

  Cenário: Pedido concluído é cancelado pelo desfecho da entrega
    Dado o pedido "#3105" concluído em "2026-10-20" às "19:25"
    Quando a entrega cancela o pedido às "20:10" por "segunda falha na entrega"
    Então o pedido fica "cancelado"
