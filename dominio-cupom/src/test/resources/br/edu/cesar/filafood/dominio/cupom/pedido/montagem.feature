# language: pt

@f10-rn2
Funcionalidade: Montagem do pedido
  Todo pedido tem unidade, cliente, modalidade e ao menos um item. Cada item exige produto ativo e
  vendido na unidade, com ficha técnica e configuração de preparo, e quantidade inteira maior que
  zero. O preço do momento é gravado no item. Pedido para entrega exige endereço contido em alguma
  zona de entrega ativa. O pedido nasce no estado enviado.

  Contexto:
    Dado o cardápio da unidade "Boa Viagem":
      | produto        | preço | ficha técnica | preparo |
      | Clássico       | 19,50 | sim           | sim     |
      | Duplo          | 26,00 | sim           | sim     |
      | Batata Rústica | 12,00 | não           | não     |
      | Petit Gâteau   | 16,00 | sim           | não     |

  Cenário: Montar pedido de entrega com o preço do momento
    Quando a cliente "Ana" monta um pedido de entrega na unidade "Boa Viagem", com endereço atendido por zona:
      | produto  | quantidade |
      | Clássico | 1          |
      | Duplo    | 1          |
    Então o pedido é montado com subtotal 45,50
    E o item "Clássico" grava o preço 19,50
    E o pedido fica "enviado"

  Cenário: O preço gravado não muda quando o cardápio muda
    Dado a cliente "Ana" montou um pedido de entrega na unidade "Boa Viagem", com endereço atendido por zona:
      | produto  | quantidade |
      | Clássico | 2          |
    Quando o preço do "Clássico" muda para 21,00 no cardápio
    Então o item "Clássico" continua com o preço 19,50
    E o pedido é montado com subtotal 39,00

  Cenário: O mesmo produto pode aparecer em mais de um item
    Quando a cliente "Ana" monta um pedido de entrega na unidade "Boa Viagem", com endereço atendido por zona:
      | produto  | quantidade |
      | Clássico | 1          |
      | Clássico | 2          |
    Então o pedido é montado com 2 itens e subtotal 58,50

  Cenário: Retirada na unidade não exige zona de entrega
    Quando a cliente "Ana" monta um pedido de retirada na unidade "Boa Viagem":
      | produto  | quantidade |
      | Clássico | 1          |
    Então o pedido é montado com subtotal 19,50
    E o pedido é de "retirada na unidade"

  Cenário: Entrega com endereço fora das zonas ativas é recusada
    Quando a cliente "Ana" monta um pedido de entrega na unidade "Boa Viagem", com endereço fora das zonas:
      | produto  | quantidade |
      | Clássico | 1          |
    Então a montagem é recusada com "nenhuma zona atende o endereço"

  Cenário: Pedido sem itens é recusado
    Quando a cliente "Ana" monta um pedido de entrega na unidade "Boa Viagem" sem itens
    Então a montagem é recusada com "adicione pelo menos um item"

  Esquema do Cenário: Item que não pode ser vendido recusa o pedido inteiro
    Quando a cliente "Ana" monta um pedido de retirada na unidade "Boa Viagem":
      | produto   | quantidade   |
      | Clássico  | 1            |
      | <produto> | <quantidade> |
    Então a montagem é recusada com "<mensagem>"
    E nenhum pedido é montado

    Exemplos:
      | produto          | quantidade | mensagem                                                        |
      | Duplo            | 0          | a quantidade deve ser maior que zero                            |
      | Batata Rústica   | 1          | o produto Batata Rústica não tem ficha técnica na unidade       |
      | Petit Gâteau     | 1          | o produto Petit Gâteau não tem configuração de preparo na unidade |
      | Sanduíche Antigo | 1          | o produto não está no cardápio da unidade                       |
