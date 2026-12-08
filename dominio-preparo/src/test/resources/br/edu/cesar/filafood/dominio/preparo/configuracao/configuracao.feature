# language: pt

@f11-rn2
Funcionalidade: Configuração de preparo do produto
  Em cada unidade, o produto tem uma única estação ativa e um tempo de preparo unitário em minutos,
  maior que zero. Produto sem configuração de preparo na unidade não pode ser vendido. A mudança de
  estação ou de tempo vale para os pedidos criados depois dela e não altera prazos já gravados.

  Contexto:
    Dado as estações da unidade "Boa Viagem":
      | estação    | capacidade | estado  |
      | Chapa      | 4          | ativa   |
      | Fritadeira | 2          | ativa   |
      | Forno      | 1          | inativa |
    E a configuração de preparo da unidade "Boa Viagem":
      | produto      | estação    | tempo |
      | Clássico     | Chapa      | 8     |
      | Batata Frita | Fritadeira | 6     |

  Cenário: Definir a estação e o tempo de preparo do produto
    Quando o gestor define o preparo do "Vegetariano" na "Chapa" com 7 minutos
    Então o "Vegetariano" é preparado na "Chapa" em 7 minutos

  Cenário: O produto tem uma única estação na unidade
    Quando o gestor define o preparo da "Batata Frita" na "Chapa" com 5 minutos
    Então a "Batata Frita" é preparada na "Chapa" em 5 minutos
    E a "Batata Frita" tem uma única configuração de preparo na unidade

  Cenário: Tempo de preparo inválido não altera a configuração
    Quando o gestor define o preparo da "Batata Frita" na "Fritadeira" com 0 minutos
    Então a configuração é recusada com "o tempo de preparo deve ser maior que zero"
    E a "Batata Frita" é preparada na "Fritadeira" em 6 minutos

  Cenário: Estação inativa não recebe produtos novos
    Quando o gestor define o preparo da "Batata Rústica" no "Forno" com 15 minutos
    Então a configuração é recusada com "a estação Forno está inativa"
    E a "Batata Rústica" continua sem configuração de preparo

  Cenário: Produto sem configuração não entra na cozinha
    Quando a unidade recebe o pedido "#3112" às "19:40" com:
      | produto        | quantidade |
      | Batata Rústica | 1          |
    Então o pedido é recusado com "o produto Batata Rústica não tem configuração de preparo na unidade"
    E a fila de preparo está vazia

  Cenário: A mudança não altera o que já foi gravado
    Dado a unidade recebeu o pedido "#3107" às "19:00" com:
      | produto  | quantidade |
      | Clássico | 1          |
    Quando o gestor define o preparo do "Clássico" na "Chapa" com 12 minutos
    Então o prazo prometido do "#3107" continua "19:02"
    E o item "Clássico" do "#3107" guarda 8 minutos na "Chapa"
