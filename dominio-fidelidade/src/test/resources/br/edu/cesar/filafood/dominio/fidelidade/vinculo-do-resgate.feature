# language: pt
@f8-vinculo-dominio
Funcionalidade: Ciclo do resgate no domínio, sem integração externa
  Contexto:
    Dado um resgate pendente de 40 pontos numa conta que possuía 100

  Cenário: Entrega repetida não altera pontos
    Quando vinculo esse resgate ao pedido elegível "p1"
    E confirmo a entrega desse resgate no pedido "p1"
    E confirmo a entrega desse resgate no pedido "p1"
    Então esse resgate está "ENTREGUE" e a conta conserva 60 pontos e dois movimentos

  Esquema do Cenário: Liberação permite outro pedido sem devolução de pontos
    Quando vinculo esse resgate ao pedido elegível "p1"
    E libero esse resgate do pedido "p1" por "<motivo>"
    Então esse resgate está "PENDENTE" e a conta conserva 60 pontos e dois movimentos
    Quando vinculo esse resgate ao pedido elegível "p2"
    Então esse resgate continua no pedido "p2"
    Exemplos:
      | motivo                |
      | PEDIDO_CANCELADO      |
      | FALHA_DEFINITIVA       |
      | ESTOQUE_INSUFICIENTE   |

  Cenário: Evento antigo não conclui resgate vinculado a outro pedido
    Quando vinculo esse resgate ao pedido elegível "p1"
    E libero esse resgate do pedido "p1" por "PEDIDO_CANCELADO"
    E vinculo esse resgate ao pedido elegível "p2"
    E confirmo a entrega desse resgate no pedido "p1"
    Então esse resgate está "VINCULADO" e a conta conserva 60 pontos e dois movimentos
    E esse resgate continua no pedido "p2"
