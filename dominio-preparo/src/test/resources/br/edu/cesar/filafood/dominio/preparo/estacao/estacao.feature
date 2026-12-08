# language: pt

@f11-rn1
Funcionalidade: Cadastro de estação de preparo
  Toda estação tem nome não vazio, único na unidade, e capacidade maior que zero. A estação pode ser
  desativada sem perder o histórico e reativada a qualquer momento. Estação inativa não recebe
  produtos novos, e estação com itens na fila não pode ser desativada.

  Contexto:
    Dado as estações da unidade "Boa Viagem":
      | estação    | capacidade | estado  |
      | Chapa      | 4          | ativa   |
      | Fritadeira | 2          | ativa   |
      | Montagem   | 2          | ativa   |
      | Sucos      | 2          | ativa   |
      | Forno      | 1          | inativa |
    E a configuração de preparo da unidade "Boa Viagem":
      | produto      | estação    | tempo |
      | Clássico     | Chapa      | 8     |
      | Batata Frita | Fritadeira | 6     |

  Cenário: Cadastrar estação com nome e capacidade
    Quando o gestor cadastra a estação "Grelha" com capacidade 3 na unidade "Boa Viagem"
    Então a estação "Grelha" fica "ativa"
    E a estação "Grelha" tem capacidade 3

  Esquema do Cenário: Recusar cadastro com dado inválido
    Quando o gestor cadastra a estação "<nome>" com capacidade <capacidade> na unidade "Boa Viagem"
    Então o cadastro é recusado com "<mensagem>"
    E a unidade "Boa Viagem" continua com 5 estações

    Exemplos:
      | nome   | capacidade | mensagem                                  |
      |        | 2          | informe o nome da estação                 |
      | Grelha | 0          | a capacidade deve ser maior que zero      |
      | chapa  | 2          | já existe estação com este nome na unidade |

  Cenário: O mesmo nome pode existir em outra unidade
    Quando o gestor cadastra a estação "Chapa" com capacidade 2 na unidade "Centro"
    Então a estação "Chapa" da unidade "Centro" fica "ativa"

  Cenário: Editar a capacidade da estação
    Quando o gestor muda a capacidade da "Fritadeira" para 3
    Então a estação "Fritadeira" tem capacidade 3

  Cenário: Desativar estação sem itens na fila
    Quando o gestor desativa a estação "Sucos"
    Então a estação "Sucos" fica "inativa"

  Cenário: Estação com itens na fila não é desativada
    Dado o pedido "#3107" enviado com 1 "Clássico"
    Quando o gestor desativa a estação "Chapa"
    Então o cadastro é recusado com "a estação tem itens na fila e não pode ser desativada"
    E a estação "Chapa" fica "ativa"

  Cenário: Itens já prontos não seguram a estação
    Dado o pedido "#3106" em preparo com 1 "Clássico" pronto e 1 "Batata Frita" pendente
    Quando o gestor desativa a estação "Chapa"
    Então a estação "Chapa" fica "inativa"

  Cenário: Reativar estação inativa
    Quando o gestor reativa a estação "Forno"
    Então a estação "Forno" fica "ativa"
