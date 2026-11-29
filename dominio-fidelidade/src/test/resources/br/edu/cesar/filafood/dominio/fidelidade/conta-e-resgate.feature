# language: pt
# Fatia executável de F8 RN 1–3. Integrações de pedido/estoque/entrega ainda não implementadas.
Funcionalidade: Conta de fidelidade e resgate de recompensas

  @f8-rn2 @f8-pontos-vazio
  Cenário: Conta nova sem movimentações
    Dado uma conta do cliente "cliente-1" com 0 pontos de uma entrega anterior
    Então o saldo deve ser 0 pontos
    E devem existir 0 resgates e 0 movimentações

  @f8-rn2 @f8-credito-liquido
  Esquema do Cenário: Creditar apenas reais inteiros do valor líquido informado
    Dado uma conta do cliente "cliente-1" com 0 pontos de uma entrega anterior
    Quando confirmo a entrega "p1" com valor líquido de produtos "<valor>" por 1 vezes
    Então a operação deve terminar sem recusa
    E o saldo deve ser <pontos> pontos
    E devem existir 0 resgates e 1 movimentações
    Exemplos:
      | valor | pontos |
      | 39.90 | 39     |
      | 35.50 | 35     |
      | 0.99  | 0      |
      | 0.00  | 0      |

  @f8-rn2 @f8-credito-unico
  Cenário: Repetir entrega sem duplicar pontos
    Dado uma conta do cliente "cliente-1" com 40 pontos de uma entrega anterior
    Quando confirmo a entrega "p1" com valor líquido de produtos "39.00" por 2 vezes
    Então a operação deve terminar sem recusa
    E o saldo deve ser 79 pontos
    E devem existir 0 resgates e 2 movimentações

  @f8-rn2
  Cenário: Repetir origem com valor divergente
    Dado uma conta do cliente "cliente-1" com 40 pontos de uma entrega anterior
    Quando confirmo a entrega "anterior" com valor líquido de produtos "41.00" por 1 vezes
    Então a operação deve ser recusada com "o pedido já foi creditado com outro valor"
    E o saldo deve ser 40 pontos
    E devem existir 0 resgates e 1 movimentações

  @f8-rn3 @f8-resgate-confirmar
  Cenário: Resgatar uma única vez
    Dado uma conta do cliente "cliente-1" com 120 pontos de uma entrega anterior
    E uma recompensa ativa de 1 produto por 80 pontos
    Quando confirmo o resgate "r1" por 2 vezes
    Então a operação deve terminar sem recusa
    E o saldo deve ser 40 pontos
    E devem existir 1 resgates e 2 movimentações
    E o resgate "r1" deve estar "PENDENTE" com custo 80

  @f8-rn3 @f8-resgate-sem-pontos
  Cenário: Recusar resgate sem saldo
    Dado uma conta do cliente "cliente-1" com 40 pontos de uma entrega anterior
    E uma recompensa ativa de 1 produto por 80 pontos
    Quando confirmo o resgate "r1" por 1 vezes
    Então a operação deve ser recusada com "saldo de pontos insuficiente"
    E o saldo deve ser 40 pontos
    E devem existir 0 resgates e 1 movimentações

  @f8-rn3 @f8-resgate-cancelado
  Cenário: Cancelar duas vezes devolve uma vez
    Dado uma conta do cliente "cliente-1" com 120 pontos de uma entrega anterior
    E uma recompensa ativa de 1 produto por 80 pontos
    Quando confirmo o resgate "r1" por 1 vezes
    E cancelo o resgate "r1" por 2 vezes
    Então a operação deve terminar sem recusa
    E o saldo deve ser 120 pontos
    E devem existir 1 resgates e 3 movimentações
    E o resgate "r1" deve estar "CANCELADO" com custo 80

  @f8-rn1 @f8-edicao-preserva-resgate
  Cenário: Edição preserva custo confirmado
    Dado uma conta do cliente "cliente-1" com 120 pontos de uma entrega anterior
    E uma recompensa ativa de 1 produto por 80 pontos
    Quando confirmo o resgate "r1" por 1 vezes
    E edito a recompensa para nome "Especial" quantidade 2 e custo 90
    Então a operação deve terminar sem recusa
    E a oferta deve manter nome "Especial" quantidade 2 custo 90 e estado "ATIVA"
    E o resgate "r1" deve estar "PENDENTE" com custo 80
    E o saldo deve ser 40 pontos

  @f8-rn1 @f8-edicao-invalida
  Cenário: Edição inválida não grava parcialmente
    Dado uma recompensa ativa de 1 produto por 80 pontos
    Quando desativo a recompensa
    E edito a recompensa para nome "Novo" quantidade 2 e custo 0
    Então a operação deve ser recusada com "o custo em pontos deve ser maior que zero"
    E a oferta deve manter nome "Clássico" quantidade 1 custo 80 e estado "INATIVA"

  @f8-rn1 @f8-recompensa-inativa
  Cenário: Oferta desativada não admite novo resgate
    Dado uma conta do cliente "cliente-1" com 120 pontos de uma entrega anterior
    E uma recompensa ativa de 1 produto por 80 pontos
    Quando desativo a recompensa
    E confirmo o resgate "r1" por 1 vezes
    Então a operação deve ser recusada com "a recompensa não está ativa"
    E o saldo deve ser 120 pontos
    E devem existir 0 resgates e 1 movimentações

  @f8-rn1 @f8-exclusao-historico
  Cenário: Excluir oferta preserva resgate e pontos
    Dado uma conta do cliente "cliente-1" com 120 pontos de uma entrega anterior
    E uma recompensa ativa de 1 produto por 80 pontos
    Quando confirmo o resgate "r1" por 1 vezes
    E excluo a recompensa
    Então a recompensa não deve aparecer no catálogo
    E o resgate "r1" deve estar "PENDENTE" com custo 80
    E o saldo deve ser 40 pontos
