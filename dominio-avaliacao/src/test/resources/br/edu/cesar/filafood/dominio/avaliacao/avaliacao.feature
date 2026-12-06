# language: pt
Funcionalidade: Avaliação do pedido
  O cliente avalia o pedido depois de concluído, com nota de 1 a 5 e comentário opcional,
  e a unidade consulta as avaliações recebidas.

  Contexto:
    Dado a unidade "boa-viagem" com o pedido "1337" do cliente "ana" com os produtos "Clássico" e "Batata"

  @f12-rn1
  Cenário: Pedido concluído pode ser avaliado
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "ana" avalia o pedido "1337" com nota "4" e comentário "Lanche chegou quente"
    Então a avaliação é registrada
    E existe 1 avaliação do pedido "1337"

  @f12-rn1
  Esquema do Cenário: Pedido que não está concluído não pode ser avaliado
    Dado que o pedido "1337" está "<estado>"
    Quando o cliente "ana" avalia o pedido "1337" com nota "4" e comentário ""
    Então a avaliação é recusada com "só pedidos concluídos podem ser avaliados"
    E existe 0 avaliação do pedido "1337"

    Exemplos:
      | estado       |
      | em preparo   |
      | enviado      |
      | recusado     |
      | cancelado    |

  @f12-rn1
  Cenário: Só o cliente do pedido pode avaliá-lo
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "bruno" avalia o pedido "1337" com nota "5" e comentário ""
    Então a avaliação é recusada com "só o cliente do pedido pode avaliá-lo"

  @f12-rn2
  Esquema do Cenário: Notas de 1 a 5 são aceitas
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "ana" avalia o pedido "1337" com nota "<nota>" e comentário ""
    Então a avaliação é registrada
    E a nota registrada é <nota>

    Exemplos:
      | nota |
      | 1    |
      | 3    |
      | 5    |

  @f12-rn2
  Esquema do Cenário: Notas fora do intervalo ou não inteiras são recusadas
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "ana" avalia o pedido "1337" com nota "<nota>" e comentário ""
    Então a avaliação é recusada com "a nota deve ser um número inteiro de 1 a 5"
    E existe 0 avaliação do pedido "1337"

    Exemplos:
      | nota |
      | 0    |
      | 6    |
      | 3,5  |
      | 3.5  |
      | -1   |
      | abc  |

  @f12-rn2
  Cenário: Nota em branco é recusada
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "ana" avalia o pedido "1337" com nota "" e comentário ""
    Então a avaliação é recusada com "informe a nota de 1 a 5"

  @f12-rn3
  Cenário: Uma segunda avaliação do mesmo pedido é recusada e a primeira não muda
    Dado que o pedido "1337" está "concluído"
    E o cliente "ana" avalia o pedido "1337" com nota "4" e comentário "Bom"
    Quando o cliente "ana" avalia o pedido "1337" com nota "1" e comentário "Mudei de ideia"
    Então a avaliação é recusada com "este pedido já foi avaliado"
    E existe 1 avaliação do pedido "1337"
    E a nota registrada é 4

  @f12-rn4
  Cenário: Comentário é opcional
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "ana" avalia o pedido "1337" com nota "5" e comentário ""
    Então a avaliação é registrada
    E a avaliação não tem comentário

  @f12-rn4
  Cenário: Comentário de exatamente 500 caracteres é aceito
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "ana" avalia o pedido "1337" com nota "5" e um comentário de 500 caracteres
    Então a avaliação é registrada

  @f12-rn4
  Cenário: Comentário de 501 caracteres é recusado
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "ana" avalia o pedido "1337" com nota "5" e um comentário de 501 caracteres
    Então a avaliação é recusada com "o comentário deve ter no máximo 500 caracteres"

  @f12-rn4
  Cenário: Comentário só com espaços é recusado
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "ana" avalia o pedido "1337" com nota "5" e comentário "     "
    Então a avaliação é recusada com "o comentário não pode conter apenas espaços"

  @f12-rn5
  Cenário: Unidade e produtos vêm do pedido
    Dado que o pedido "1337" está "concluído"
    Quando o cliente "ana" avalia o pedido "1337" com nota "4" e comentário ""
    Então a avaliação é registrada
    E a avaliação guarda o pedido "1337" e a unidade "boa-viagem"
    E a avaliação guarda os produtos "Clássico" e "Batata"
    E a avaliação tem data e hora de registro

  @f12-rn6
  Cenário: Consulta da unidade mostra média, comentários e distribuição
    Dado avaliações da unidade "boa-viagem" com as notas 5, 4 e 3, sendo 2 com comentário
    Quando consulto as avaliações da unidade "boa-viagem"
    Então o total é 3 e a nota média é "4,0"
    E 2 têm comentário
    E a distribuição tem 1 avaliação de nota 5, 1 de nota 4 e 1 de nota 3

  @f12-rn6
  Cenário: A média usa uma casa decimal, metade para cima
    Dado avaliações da unidade "boa-viagem" com as notas 5, 4, 4 e 4, sendo 0 com comentário
    Quando consulto as avaliações da unidade "boa-viagem"
    Então o total é 4 e a nota média é "4,3"

  @f12-rn6
  Cenário: Sem avaliações a consulta não calcula média
    Quando consulto as avaliações da unidade "boa-viagem"
    Então o total é 0 e não há nota média

  @f12-rn6
  Cenário: Consulta por produto
    Dado avaliações da unidade "boa-viagem" com as notas 5, 4 e 3, sendo 2 com comentário
    Quando consulto as avaliações do produto "Clássico" da unidade "boa-viagem"
    Então o total é 3 e a nota média é "4,0"
    Quando consulto as avaliações do produto "Milk-shake" da unidade "boa-viagem"
    Então o total é 0 e não há nota média

  @f12-rn6
  Cenário: A consulta não mostra dados pessoais do cliente
    Dado avaliações da unidade "boa-viagem" com as notas 5, 4 e 3, sendo 2 com comentário
    Quando consulto as avaliações da unidade "boa-viagem"
    Então as avaliações listadas mostram nota, comentário, produtos e data, e nenhum dado do cliente
