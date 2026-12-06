# language: pt
Funcionalidade: Retirada do pedido com senha
  O pedido de retirada recebe uma senha, aparece na lista de chamada quando fica pronto e é entregue
  ao cliente pelo atendente, que confere a senha. Hoje, nestes cenários, é 2026-12-05, 12:00 (UTC).

  # ---------- RN 1: senha ----------

  @f14-rn1
  Cenário: A primeira senha do dia é 001 e a seguinte é 002
    Quando o pedido "1349" da unidade "boa-viagem" é recebido como "retirada"
    E o pedido "1355" da unidade "boa-viagem" é recebido como "retirada"
    Então a senha do pedido "1349" é "001"
    E a senha do pedido "1355" é "002"

  @f14-rn1
  Cenário: Cada unidade tem a própria sequência
    Quando o pedido "1349" da unidade "boa-viagem" é recebido como "retirada"
    E o pedido "1350" da unidade "centro" é recebido como "retirada"
    Então a senha do pedido "1349" é "001"
    E a senha do pedido "1350" é "001"

  @f14-rn1
  Cenário: A sequência recomeça a cada dia
    Quando o pedido "1349" da unidade "boa-viagem" é recebido como "retirada"
    E passa um dia
    E o pedido "1400" da unidade "boa-viagem" é recebido como "retirada"
    Então a senha do pedido "1349" é "001"
    E a senha do pedido "1400" é "001"

  @f14-rn1
  Cenário: O mesmo pedido não ganha uma segunda senha
    Quando o pedido "1349" da unidade "boa-viagem" é recebido como "retirada"
    E o pedido "1349" da unidade "boa-viagem" é recebido como "retirada"
    Então a senha do pedido "1349" é "001"
    E a unidade "boa-viagem" já emitiu 1 senhas hoje

  @f14-rn1
  Cenário: Pedido de entrega não recebe senha
    Quando o pedido "1360" da unidade "boa-viagem" é recebido como "entrega"
    Então a operação é recusada com "só pedido de retirada recebe senha"

  @f14-rn1
  Cenário: As senhas do dia podem chegar a 999 e depois acabam
    Dado que a unidade "boa-viagem" já emitiu 999 senhas hoje
    Quando o pedido "2000" da unidade "boa-viagem" é recebido como "retirada"
    Então a operação é recusada com "as senhas do dia acabaram"

  # ---------- RN 2: lista de chamada ----------

  @f14-rn2
  Cenário: Pedido pronto passa a aguardar a retirada e aparece na lista
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    Quando o pedido "1349" fica pronto
    Então o pedido "1349" está "aguardando retirada"
    E a lista de chamada da unidade "boa-viagem" mostra as senhas "001"

  @f14-rn2
  Cenário: Pedido ainda em preparo não aparece na lista
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    Então o pedido "1349" está "aguardando preparo"
    E a lista de chamada da unidade "boa-viagem" está vazia

  @f14-rn2
  Cenário: A lista vai do mais antigo para o mais recente
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1355" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1362" da unidade "boa-viagem" recebido como "retirada"
    Quando o pedido "1355" fica pronto
    E passam 5 minutos
    E o pedido "1362" fica pronto
    E passam 5 minutos
    E o pedido "1349" fica pronto
    Então a lista de chamada da unidade "boa-viagem" mostra as senhas "002, 003, 001"

  @f14-rn2
  Cenário: A lista mostra só a unidade consultada
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1350" da unidade "centro" recebido como "retirada"
    Quando o pedido "1349" fica pronto
    E o pedido "1350" fica pronto
    Então a lista de chamada da unidade "centro" mostra as senhas "001"

  @f14-rn2
  Cenário: Um pedido já pronto não fica pronto de novo
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando o pedido "1349" fica pronto
    Então a operação é recusada com "o pedido não está aguardando preparo"

  # ---------- RN 3: entrega do produto ----------

  @f14-rn3
  Cenário: O atendente entrega o produto conferindo a senha
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando passam 10 minutos
    E o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "001"
    Então a operação termina sem recusa
    E o pedido "1349" está "entregue"
    E a retirada do pedido "1349" registra o funcionário "carla" e o horário "2026-12-05T12:10:00Z"
    E a lista de chamada da unidade "boa-viagem" está vazia

  @f14-rn3
  Cenário: A senha digitada sem zeros à esquerda vale a mesma senha
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "1"
    Então o pedido "1349" está "entregue"

  @f14-rn3
  Cenário: Senha que não está aguardando retirada é recusada
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "031"
    Então a operação é recusada com "a senha 031 não está aguardando retirada"
    E o pedido "1349" está "aguardando retirada"

  @f14-rn3
  Cenário: Pedido ainda em preparo não pode ser entregue
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    Quando o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "001"
    Então a operação é recusada com "a senha 001 não está aguardando retirada"

  @f14-rn3
  Cenário: Pedido já entregue não pode ser entregue de novo
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    E o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "001"
    Quando o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "001"
    Então a operação é recusada com "a senha 001 não está aguardando retirada"

  @f14-rn3
  Cenário: A senha de outra unidade não vale
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando o atendente "paula" entrega o produto da unidade "centro" com a senha "001"
    Então a operação é recusada com "a senha 001 não está aguardando retirada"

  @f14-rn3
  Esquema do Cenário: Senha digitada de forma inválida é recusada
    Quando o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "<senha>"
    Então a operação é recusada com "<mensagem>"

    Exemplos:
      | senha | mensagem                          |
      | abc   | a senha deve conter apenas números |
      | 0     | a senha deve conter apenas números |
      | 1000  | a senha deve conter apenas números |
      | -5    | a senha deve conter apenas números |
      |       | informe a senha do pedido         |

  @f14-rn3
  Cenário: A entrega exige o funcionário
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando o atendente "" entrega o produto da unidade "boa-viagem" com a senha "001"
    Então a operação é recusada com "informe o funcionário que entrega o pedido"
    E o pedido "1349" está "aguardando retirada"

  # ---------- RN 4: prazo de retirada ----------

  @f14-rn4
  Cenário: Antes de 30 minutos o pedido não é sinalizado
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando passam 29 minutos
    Então o pedido "1349" não está sinalizado como não retirado
    E a unidade "boa-viagem" tem 0 pedidos não retirados

  @f14-rn4
  Cenário: Com 30 minutos o pedido é sinalizado e continua na lista
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando passam 30 minutos
    Então o pedido "1349" está sinalizado como não retirado
    E a unidade "boa-viagem" tem 1 pedidos não retirados
    E a lista de chamada da unidade "boa-viagem" mostra as senhas "001"

  @f14-rn4
  Cenário: Nada é cancelado automaticamente e o pedido sinalizado ainda pode ser entregue
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    E passam 120 minutos
    Então o pedido "1349" está "aguardando retirada"
    Quando o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "001"
    Então o pedido "1349" está "entregue"
    E o pedido "1349" não está sinalizado como não retirado

  # ---------- RN 5: remoção da lista ----------

  @f14-rn5
  Cenário: O atendente remove o pedido da lista de chamada
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando o atendente "carla" remove o produto da unidade "boa-viagem" com a senha "001"
    Então a operação termina sem recusa
    E o pedido "1349" está "removido"
    E a retirada do pedido "1349" registra o funcionário "carla" e o horário "2026-12-05T12:00:00Z"
    E a lista de chamada da unidade "boa-viagem" está vazia

  @f14-rn5
  Cenário: Pedido removido não pode mais ser entregue pela senha
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    E o atendente "carla" remove o produto da unidade "boa-viagem" com a senha "001"
    Quando o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "001"
    Então a operação é recusada com "a senha 001 não está aguardando retirada"

  @f14-rn5
  Cenário: Pedido não retirado também pode ser removido
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    E passam 45 minutos
    Quando o atendente "carla" remove o produto da unidade "boa-viagem" com a senha "001"
    Então o pedido "1349" está "removido"

  @f14-rn5
  Cenário: Pedido já entregue não pode ser removido
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    E o atendente "carla" entrega o produto da unidade "boa-viagem" com a senha "001"
    Quando o atendente "carla" remove o produto da unidade "boa-viagem" com a senha "001"
    Então a operação é recusada com "a senha 001 não está aguardando retirada"
    E o pedido "1349" está "entregue"

  @f14-rn5
  Cenário: A remoção exige o funcionário
    Dado o pedido "1349" da unidade "boa-viagem" recebido como "retirada"
    E o pedido "1349" fica pronto
    Quando o atendente "" remove o produto da unidade "boa-viagem" com a senha "001"
    Então a operação é recusada com "informe o funcionário que remove o pedido"
    E o pedido "1349" está "aguardando retirada"
