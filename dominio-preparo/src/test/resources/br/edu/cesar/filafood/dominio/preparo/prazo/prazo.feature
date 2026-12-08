# language: pt

@f11-rn3
Funcionalidade: Estimativa do prazo prometido
  Para cada estação envolvida, o fim estimado é a carga atual da estação mais o tempo do pedido na
  estação: a soma do tempo unitário vezes a quantidade, dividida pela capacidade e arredondada para
  cima. As estações trabalham em paralelo, e o prazo é o maior fim estimado somado à hora de
  recebimento. O prazo é gravado e não é recalculado. Estação inativa impede o pedido.

  Contexto:
    Dado as estações da unidade "Boa Viagem":
      | estação    | capacidade | estado  |
      | Chapa      | 4          | ativa   |
      | Fritadeira | 2          | ativa   |
      | Montagem   | 2          | ativa   |
      | Forno      | 1          | inativa |
    E a configuração de preparo da unidade "Boa Viagem":
      | produto        | estação    | tempo |
      | Clássico       | Chapa      | 8     |
      | Duplo          | Chapa      | 10    |
      | Vegetariano    | Chapa      | 7     |
      | Batata Frita   | Fritadeira | 6     |
      | Salada da Casa | Montagem   | 4     |
      | Petit Gâteau   | Forno      | 12    |

  Cenário: O prazo do #3107 soma a carga da Chapa ao tempo do pedido nela
    Dado a carga da "Chapa" é de 36 minutos
    Quando a unidade recebe o pedido "#3107" às "19:00" com:
      | produto  | quantidade |
      | Clássico | 1          |
      | Duplo    | 1          |
    Então o prazo prometido do "#3107" é "19:41"

  Cenário: As estações trabalham em paralelo e vale o maior fim
    Dado a carga da "Chapa" é de 54 minutos
    E a carga da "Fritadeira" é de 12 minutos
    Quando a unidade recebe o pedido "#3109" às "19:15" com:
      | produto      | quantidade |
      | Vegetariano  | 1          |
      | Batata Frita | 1          |
    Então o prazo prometido do "#3109" é "20:11"

  Esquema do Cenário: O tempo na estação é dividido pela capacidade e arredondado para cima
    Quando a unidade recebe o pedido "#3110" às "19:20" com:
      | produto      | quantidade   |
      | Batata Frita | <quantidade> |
    Então o prazo prometido do "#3110" é "<prazo>"

    Exemplos:
      | quantidade | prazo |
      | 1          | 19:23 |
      | 2          | 19:26 |
      | 3          | 19:29 |

  Cenário: A carga conta só os itens pendentes de pedidos enviados ou em preparo
    Dado o pedido "#3101" em preparo com 2 "Clássico" pendentes
    E o pedido "#3105" concluído com 3 "Duplo"
    E o pedido "#3106" em preparo com 1 "Clássico" pronto e 1 "Batata Frita" pendente
    Quando a unidade recebe o pedido "#3111" às "19:30" com:
      | produto  | quantidade |
      | Clássico | 1          |
    Então a carga da "Chapa" no recebimento era de 16 minutos
    E o prazo prometido do "#3111" é "19:48"

  Cenário: Estação inativa impede o pedido
    Quando a unidade recebe o pedido "#3112" às "19:40" com:
      | produto      | quantidade |
      | Clássico     | 1          |
      | Petit Gâteau | 1          |
    Então o pedido é recusado com "a estação Forno está inativa"
    E a fila de preparo está vazia

  Cenário: O prazo gravado não é recalculado quando a carga muda
    Dado a unidade recebeu o pedido "#3107" às "19:00" com:
      | produto  | quantidade |
      | Clássico | 1          |
    E a carga da "Chapa" é de 40 minutos
    Então o prazo prometido do "#3107" continua "19:02"
