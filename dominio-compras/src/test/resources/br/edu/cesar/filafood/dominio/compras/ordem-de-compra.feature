# language: pt

@f7-rn5
Funcionalidade: Ordem de compra e seus estados

  Contexto:
    Dado que o fornecedor "Mercado Central" está cadastrado
    E o insumo "Pão" está "ativo" no estoque
    E o gestor inclui "Pão" no catálogo com preço 0.45, mínimo 20 e prazo 4 dias

  Cenário: Criar a ordem em rascunho com o preço do catálogo
    Quando o gestor cria uma ordem de compra com 40 de "Pão"
    Então a ordem fica "rascunho"
    E o item de "Pão" na ordem tem quantidade 40 e preço 0.45
    E o valor total da ordem é 18.00

  Cenário: O preço gravado na ordem não muda quando o catálogo muda
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    Quando o gestor altera o item de "Pão" para preço 0.50, mínimo 10 e prazo 3 dias
    Então o item de "Pão" na ordem tem quantidade 40 e preço 0.45

  Cenário: Recusar ordem para fornecedor inativo
    Dado o gestor desativa o fornecedor
    Quando o gestor cria uma ordem de compra com 40 de "Pão"
    Então a operação de compras é recusada por "o fornecedor está inativo"
    E nenhuma ordem é criada

  Cenário: Recusar ordem sem itens
    Quando o gestor cria uma ordem de compra sem itens
    Então a operação de compras é recusada por "a ordem precisa de ao menos um item"
    E nenhuma ordem é criada

  Cenário: Recusar insumo fora do catálogo do fornecedor
    Dado o insumo "Carne" está "ativo" no estoque
    Quando o gestor cria uma ordem de compra com 5 de "Carne"
    Então a operação de compras é recusada por "o insumo não está no catálogo do fornecedor"

  Cenário: Recusar insumo inativo
    Dado o insumo "Pão" fica "inativo" no estoque
    Quando o gestor cria uma ordem de compra com 40 de "Pão"
    Então a operação de compras é recusada por "o insumo está inativo"

  Cenário: Recusar quantidade abaixo da mínima do catálogo
    Quando o gestor cria uma ordem de compra com 10 de "Pão"
    Então a operação de compras é recusada por "a quantidade é menor que a mínima do catálogo"

  Cenário: Recusar o mesmo insumo repetido na ordem
    Quando o gestor cria uma ordem de compra com 20 de "Pão" e 30 de "Pão"
    Então a operação de compras é recusada por "o insumo já está na ordem"

  Cenário: Alterar a quantidade em rascunho mantém o preço gravado
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    Quando o gestor altera a quantidade de "Pão" na ordem para 60
    Então o item de "Pão" na ordem tem quantidade 60 e preço 0.45

  Cenário: Enviar a ordem grava data e hora de cada transição
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    Quando o gestor envia a ordem
    Então a ordem fica "enviada"
    E a ordem registra as transições "rascunho, enviada" com data e hora

  Cenário: A ordem enviada não pode ser alterada
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    E o gestor envia a ordem
    Quando o gestor altera a quantidade de "Pão" na ordem para 60
    Então a operação de compras é recusada por "a ordem só pode ser alterada em rascunho"
    E o item de "Pão" na ordem tem quantidade 40 e preço 0.45

  Cenário: Não pular etapa: receber antes de enviar
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    Quando o gestor recebe 40 de "Pão"
    Então a operação de compras é recusada por "a ordem precisa ser enviada antes do recebimento"
    E a ordem fica "rascunho"

  Cenário: Não enviar duas vezes
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    E o gestor envia a ordem
    Quando o gestor envia a ordem
    Então a operação de compras é recusada por "só a ordem em rascunho pode ser enviada"

  Cenário: Cancelar a ordem em rascunho
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    Quando o gestor cancela a ordem
    Então a ordem fica "cancelada"
    E a ordem registra as transições "rascunho, cancelada" com data e hora

  Cenário: Cancelar a ordem enviada sem recebimento
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    E o gestor envia a ordem
    Quando o gestor cancela a ordem
    Então a ordem fica "cancelada"

  Cenário: Recusar o cancelamento depois de um recebimento
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    E o gestor envia a ordem
    E o gestor recebe 10 de "Pão"
    Quando o gestor cancela a ordem
    Então a operação de compras é recusada por "a ordem só pode ser cancelada em rascunho ou enviada sem recebimento"
    E a ordem fica "recebida parcialmente"

  Cenário: A ordem cancelada não volta a andar
    Dado o gestor cria uma ordem de compra com 40 de "Pão"
    E o gestor cancela a ordem
    Quando o gestor envia a ordem
    Então a operação de compras é recusada por "só a ordem em rascunho pode ser enviada"
    E a ordem fica "cancelada"
