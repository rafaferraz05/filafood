# language: pt

@f10-rn1
Funcionalidade: Cadastro de cupom
  Todo cupom tem código único na rede, tipo percentual ou valor fixo, valor maior que zero, validade,
  valor mínimo de subtotal, limites de uso e as unidades onde vale. Cupom desativado não é aceito em
  novos pedidos, mantém o histórico e pode ser reativado. Hoje, nestes cenários, é 2026-10-20.

  Cenário: Cadastrar cupom de valor fixo
    Quando o gestor cadastra o cupom "FILA10" de valor fixo 10,00, válido de "2026-10-01" a "2026-10-31", com valor mínimo 39,00, limite total 200 e limite por cliente 1, na unidade "Boa Viagem"
    Então o cupom "FILA10" fica "ativo"

  Cenário: Cadastrar cupom percentual com desconto máximo, só no primeiro pedido
    Quando o gestor cadastra o cupom "bemvindo" percentual de 10 com desconto máximo 15,00, válido de "2026-10-01" a "2026-12-31", com valor mínimo 30,00, limite total 500 e limite por cliente 1, nas unidades "Boa Viagem" e "Centro", só no primeiro pedido
    Então o cupom "BEMVINDO" fica "ativo"
    E o cupom "BEMVINDO" vale só no primeiro pedido do cliente

  Cenário: O código é único na rede, sem diferença de maiúsculas
    Dado o cupom "FILA10" cadastrado
    Quando o gestor cadastra outro cupom com o código "fila10"
    Então o cadastro é recusado com "já existe cupom com este código"
    E a rede tem 1 cupom

  Esquema do Cenário: Recusar cadastro com dado inválido
    Quando o gestor cadastra um cupom em que "<campo>" é "<valor>"
    Então o cadastro é recusado com "<mensagem>"
    E a rede tem 0 cupom

    Exemplos:
      | campo              | valor      | mensagem                                              |
      | código             |            | informe o código do cupom                             |
      | valor fixo         | 0          | o valor do cupom deve ser maior que zero              |
      | percentual         | 0,5        | o percentual deve estar entre 1 e 100                 |
      | percentual         | 101        | o percentual deve estar entre 1 e 100                 |
      | desconto máximo    | 0          | o desconto máximo deve ser maior que zero             |
      | fim da validade    | 2026-09-30 | o fim da validade não pode ser anterior ao início     |
      | valor mínimo       | -1         | o valor mínimo do subtotal não pode ser negativo      |
      | limite total       | 0          | o limite total de usos deve ser maior que zero        |
      | limite por cliente | 0          | o limite de usos por cliente deve ser maior que zero  |
      | unidades           |            | informe ao menos uma unidade do cupom                 |

  Cenário: A edição mantém o código único
    Dado os cupons "FILA10" e "CENTRO15" cadastrados
    Quando o gestor muda o código do cupom "CENTRO15" para "FILA10"
    Então o cadastro é recusado com "já existe cupom com este código"
    E o cupom "CENTRO15" continua com o código "CENTRO15"

  Cenário: Editar o valor mínimo do cupom
    Dado o cupom "FILA10" cadastrado
    Quando o gestor muda o valor mínimo do cupom "FILA10" para 45,00
    Então o cupom "FILA10" tem valor mínimo 45,00

  Cenário: Desativar cupom sem perder os usos
    Dado o cupom "PRIMAVERA" cadastrado com 12 usos
    Quando o gestor desativa o cupom "PRIMAVERA"
    Então o cupom "PRIMAVERA" fica "desativado"
    E o cupom "PRIMAVERA" continua com 12 usos

  Cenário: Reativar cupom desativado
    Dado o cupom "PRIMAVERA" desativado
    Quando o gestor reativa o cupom "PRIMAVERA"
    Então o cupom "PRIMAVERA" fica "ativo"

  Cenário: Cupom ativo com a validade vencida aparece como expirado
    Dado o cupom "VERAO25" cadastrado com validade de "2026-01-01" a "2026-03-31"
    Então o cupom "VERAO25" fica "expirado"
