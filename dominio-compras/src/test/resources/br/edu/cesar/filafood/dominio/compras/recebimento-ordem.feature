# language: pt

@f7-rn6
Funcionalidade: Recebimento e entrada no estoque

  Contexto:
    Dado que o fornecedor "Mercado Central" está cadastrado
    E o insumo "Pão" está "ativo" no estoque
    E o insumo "Carne" está "ativo" no estoque
    E o gestor inclui "Pão" no catálogo com preço 0.45, mínimo 20 e prazo 4 dias
    E o gestor inclui "Carne" no catálogo com preço 22.00, mínimo 5 e prazo 2 dias
    E o gestor cria uma ordem de compra com 40 de "Pão" e 10 de "Carne"
    E o gestor envia a ordem

  Cenário: Recebimento parcial gera a entrada e mantém a ordem aberta
    Quando o gestor recebe 25 de "Pão"
    Então a ordem fica "recebida parcialmente"
    E o estoque recebe a entrada por compra de 25 de "Pão" ao custo 0.45
    E o item de "Pão" na ordem tem 15 pendentes

  Cenário: Receber todos os itens conclui a ordem
    Quando o gestor recebe 40 de "Pão"
    E o gestor recebe 10 de "Carne"
    Então a ordem fica "recebida"
    E o estoque recebe 2 entradas por compra
    E a ordem registra as transições "rascunho, enviada, recebida parcialmente, recebida" com data e hora

  Cenário: Receber o mesmo item em várias partes
    Quando o gestor recebe 15 de "Pão"
    E o gestor recebe 25 de "Pão"
    E o gestor recebe 10 de "Carne"
    Então a ordem fica "recebida"
    E o estoque recebe 3 entradas por compra

  Esquema do Cenário: Recusar quantidade inválida no recebimento
    Quando o gestor recebe <quantidade> de "Pão"
    Então a operação de compras é recusada por "<mensagem>"
    E o estoque não recebe entrada por compra
    E a ordem fica "enviada"

    Exemplos:
      | quantidade | mensagem                                            |
      | 0          | a quantidade recebida deve ser maior que zero       |
      | 41         | a quantidade recebida ultrapassa a pendente do item |

  Cenário: Recusar quantidade acima do que ainda está pendente
    Dado o gestor recebe 30 de "Pão"
    Quando o gestor recebe 15 de "Pão"
    Então a operação de compras é recusada por "a quantidade recebida ultrapassa a pendente do item"
    E o item de "Pão" na ordem tem 10 pendentes
    E o estoque recebe 1 entrada por compra

  Cenário: Recusar o recebimento de insumo inativo
    Dado o insumo "Pão" fica "inativo" no estoque
    Quando o gestor recebe 40 de "Pão"
    Então a operação de compras é recusada por "o insumo está inativo"
    E o estoque não recebe entrada por compra

  Cenário: A ordem recebida não aceita novo recebimento
    Dado o gestor recebe 40 de "Pão"
    E o gestor recebe 10 de "Carne"
    Quando o gestor recebe 1 de "Pão"
    Então a operação de compras é recusada por "a ordem recebida ou cancelada não pode ser alterada"
    E o estoque recebe 2 entradas por compra
