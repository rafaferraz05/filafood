# language: pt

@f11-rn5
Funcionalidade: Início e conclusão do preparo
  Iniciar o preparo aciona a baixa automática do estoque. Se a baixa for recusada por falta de saldo,
  o preparo não inicia e o pedido é recusado com o motivo. Em preparo, cada item é marcado como pronto
  pela sua estação, e a hora é gravada. Quando todos os itens estão prontos, o pedido passa a
  concluído, com data e hora. O de entrega segue para a fila de despacho, e o de retirada fica
  disponível para o cliente. Não se marca item pronto em pedido que não esteja em preparo.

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
      | pedido | estado     | chegada | prazo | itens                  | destino  |
      | #3108  | enviado    | 19:10   | 19:12 | 1 Salada da Casa       | retirada |
      | #3110  | enviado    | 19:20   | 19:38 | 2 Batata Frita         | retirada |
      | #3106  | em preparo | 19:05   | 19:19 | 2 Duplo, 1 Batata Frita | retirada |
      | #3101  | em preparo | 18:55   | 18:59 | 2 Clássico             | entrega  |

  Cenário: Iniciar o preparo com a baixa do estoque aceita
    Quando a cozinha inicia o preparo do "#3110" às "19:31" e a baixa do estoque é aceita
    Então o "#3110" fica "em preparo"
    E a baixa do estoque foi acionada para o "#3110"
    E o "#3110" sai da fila de preparo

  Cenário: A baixa recusada recusa o pedido e o preparo não começa
    Quando a cozinha inicia o preparo do "#3108" às "19:31" e a baixa do estoque é recusada por "falta de saldo do insumo Alface"
    Então o "#3108" fica "recusado"
    E o motivo da recusa do "#3108" é "falta de saldo do insumo Alface"
    E o "#3108" sai da fila de preparo

  Cenário: Só se inicia o preparo de pedido enviado
    Quando a cozinha inicia o preparo do "#3106" às "19:31" e a baixa do estoque é aceita
    Então a operação é recusada com "o preparo só começa com o pedido enviado"
    E a baixa do estoque não foi acionada

  Cenário: Cada estação marca os seus itens e o último conclui o pedido
    Quando a "Fritadeira" marca pronto o item "Batata Frita" do "#3106" às "19:32"
    Então o "#3106" fica "em preparo"
    Quando a "Chapa" marca pronto o item "Duplo" do "#3106" às "19:35"
    Então o "#3106" fica "concluído"
    E o "#3106" foi concluído às "19:35"
    E o "#3106" fica disponível para a "retirada"

  Cenário: O pedido de entrega concluído segue para a fila de despacho
    Quando a "Chapa" marca pronto o item "Clássico" do "#3101" às "19:33"
    Então o "#3101" fica "concluído"
    E o "#3101" segue para a "entrega"

  Cenário: A estação só marca os próprios itens
    Quando a "Chapa" marca pronto o item "Batata Frita" do "#3106" às "19:32"
    Então a operação é recusada com "o item é preparado na estação Fritadeira"

  Cenário: Não se marca item pronto em pedido que não está em preparo
    Quando a "Fritadeira" marca pronto o item "Batata Frita" do "#3110" às "19:32"
    Então a operação é recusada com "só é possível marcar item pronto com o pedido em preparo"

  Cenário: O mesmo item não fica pronto duas vezes
    Dado a "Fritadeira" marcou pronto o item "Batata Frita" do "#3106" às "19:32"
    Quando a "Fritadeira" marca pronto o item "Batata Frita" do "#3106" às "19:33"
    Então a operação é recusada com "o item já está pronto"
