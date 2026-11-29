# language: pt
# Subconjunto de domínio. Não substitui a aceitação de interface e integração da F9.
@f9-dominio
Funcionalidade: Agenda e autorização de ocorrências recorrentes
  Contexto:
    Dado um plano confirmado de dois Clássicos às segundas quartas e sextas com limite 45

  @f9-rn2
  Cenário: Consultar próxima data sem gerar pedido
    Então a próxima ocorrência consultada em "2026-10-20T09:00" é "2026-10-21T10:00"

  @f9-rn5
  Cenário: Repetição preserva pedido e preços originais
    Quando avalio a ocorrência de "2026-10-21" em "2026-10-21T10:00" com preço unitário "19.50"
    E registro para a ocorrência de "2026-10-21" o pedido "2601"
    E avalio a ocorrência de "2026-10-21" em "2026-10-21T10:01" com preço unitário "24"
    Então a ocorrência fica "PEDIDO_REGISTRADO" com total de produtos "39"
    E existe apenas uma ocorrência no histórico e o pedido registrado é "2601"

  @f9-rn5
  Cenário: Bloquear valor superior ao limite
    Quando avalio a ocorrência de "2026-10-21" em "2026-10-21T10:00" com preço unitário "24"
    Então a ocorrência fica "NAO_GERADA" com total de produtos "48"
    E a ocorrência não autoriza pedido e informa limite excedido
    E o plano permanece "ATIVO"

  @f9-rn3
  Cenário: Pausar impede nova autorização
    Quando pauso esse plano em "2026-10-20T12:00"
    E avalio a ocorrência de "2026-10-21" em "2026-10-21T10:00" com preço unitário "19.50"
    Então a avaliação é recusada com "o plano não está ativo"

  @f9-rn3
  Cenário: Retomar sem recuperar data da pausa
    Quando pauso esse plano em "2026-10-20T12:00"
    E retomo esse plano em "2026-10-22T15:00"
    Então a próxima ocorrência consultada em "2026-10-22T15:00" é "2026-10-23T10:00"

  @f9-rn4
  Cenário: Pular apenas a próxima data
    Quando pulo a data "2026-10-21" em "2026-10-21T09:59"
    Então a próxima ocorrência consultada em "2026-10-21T09:59" é "2026-10-23T10:00"
    E o plano permanece "ATIVO"

  @f9-rn3
  Cenário: Cancelar plano preserva pedido registrado
    Quando avalio a ocorrência de "2026-10-21" em "2026-10-21T10:00" com preço unitário "19.50"
    E registro para a ocorrência de "2026-10-21" o pedido "2601"
    E cancelo esse plano em "2026-10-21T11:00"
    Então existe apenas uma ocorrência no histórico e o pedido registrado é "2601"
    E o plano permanece "CANCELADO"
