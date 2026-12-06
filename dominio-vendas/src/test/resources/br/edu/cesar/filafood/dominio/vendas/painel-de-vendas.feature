# language: pt
Funcionalidade: Painel de vendas da unidade
  O gestor da unidade escolhe um período e vê as vendas da unidade: indicadores, comparação com o
  período anterior, ranking de produtos com a participação de cada um e a média por dia da semana.
  Hoje, nestes cenários, é 2026-12-05.

  Contexto:
    Dado a unidade "boa-viagem" com o gestor "marcos", o atendente "carla" e o cozinheiro "caio"

  # ---------- RN 1: quem consulta e quais filtros ----------

  @f13-rn1
  Cenário: O gestor da unidade consulta o painel
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então a operação termina sem recusa

  @f13-rn1
  Esquema do Cenário: Quem não é gestor ativo da unidade não consulta
    Dado o funcionário "caio" está desativado
    Quando o gestor "<funcionario>" gera o relatório de "2026-11-01" a "2026-11-14"
    Então a operação é recusada com "só o gestor da unidade pode consultar o relatório de vendas"

    Exemplos:
      | funcionario |
      | carla       |
      | caio        |
      | ninguem     |

  @f13-rn1
  Cenário: Funcionário desativado perde o acesso
    Dado o funcionário "marcos" está desativado
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então a operação é recusada com "só o gestor da unidade pode consultar o relatório de vendas"

  @f13-rn1
  Cenário: O gestor só vê a própria unidade
    Dado a unidade "centro" com o gestor "paula"
    E um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    E um pedido concluído em "2026-11-03" na unidade "centro" por "entrega" com desconto "0.00" e os itens "Duplo:1:36.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então os indicadores mostram 1 pedidos, receita líquida "28,00", ticket médio "28,00", 1 itens e descontos "0,00"

  @f13-rn1
  Cenário: Data final antes da inicial
    Quando o gestor "marcos" gera o relatório de "2026-11-10" a "2026-11-03"
    Então a operação é recusada com "a data final deve ser maior ou igual à data inicial"

  @f13-rn1
  Cenário: Período com data futura
    Quando o gestor "marcos" gera o relatório de "2026-12-01" a "2026-12-06"
    Então a operação é recusada com "o período não pode ter datas futuras"

  @f13-rn1
  Cenário: Período de 366 dias é aceito
    Quando o gestor "marcos" gera o relatório de "2025-11-05" a "2026-11-05"
    Então a operação termina sem recusa

  @f13-rn1
  Cenário: Período de 367 dias é recusado
    Quando o gestor "marcos" gera o relatório de "2025-11-04" a "2026-11-05"
    Então a operação é recusada com "o período deve ter no máximo 366 dias"

  @f13-rn1
  Cenário: A modalidade é um filtro opcional
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    E um pedido concluído em "2026-11-03" por "retirada" com desconto "0.00" e os itens "Duplo:1:36.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14" só de "retirada"
    Então os indicadores mostram 1 pedidos, receita líquida "36,00", ticket médio "36,00", 1 itens e descontos "0,00"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então os indicadores mostram 2 pedidos, receita líquida "64,00", ticket médio "32,00", 2 itens e descontos "0,00"

  @f13-rn1
  Cenário: A quantidade do ranking padrão é 10
    Quando o gestor "marcos" consulta a configuração do relatório
    Então a quantidade do ranking é 10

  @f13-rn1
  Esquema do Cenário: Quantidade do ranking aceita de 1 a 50
    Quando o gestor "marcos" configura o ranking para <quantidade> produtos
    Então a operação termina sem recusa
    E a quantidade do ranking é <quantidade>

    Exemplos:
      | quantidade |
      | 1          |
      | 50         |

  @f13-rn1
  Esquema do Cenário: Quantidade do ranking fora do intervalo é recusada
    Quando o gestor "marcos" configura o ranking para <quantidade> produtos
    Então a operação é recusada com "a quantidade do ranking deve ficar entre 1 e 50"
    E a quantidade do ranking é 10

    Exemplos:
      | quantidade |
      | 0          |
      | 51         |

  # ---------- RN 2: indicadores ----------

  @f13-rn2
  Cenário: Indicadores do período e conferência da receita
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "10.00" e os itens "Clássico:2:28.00;Batata:1:14.00"
    E um pedido concluído em "2026-11-03" por "retirada" com desconto "0.00" e os itens "Duplo:1:36.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então os indicadores mostram 2 pedidos, receita líquida "96,00", ticket médio "48,00", 4 itens e descontos "10,00"
    E a receita bruta é "106,00" e a conferência fecha

  @f13-rn2
  Cenário: O ticket médio arredonda ao centavo, metade para cima
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:5.00"
    E um pedido concluído em "2026-11-03" por "entrega" com desconto "0.00" e os itens "Clássico:1:5.05"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então os indicadores mostram 2 pedidos, receita líquida "10,05", ticket médio "5,03", 2 itens e descontos "0,00"

  @f13-rn2
  Cenário: Sem pedidos o ticket médio aparece como sem vendas
    Quando o gestor "marcos" gera o relatório de "2026-09-01" a "2026-09-14"
    Então os indicadores mostram 0 pedidos, receita líquida "0,00", ticket médio "sem vendas", 0 itens e descontos "0,00"

  # ---------- RN 3: comparação com o período anterior ----------

  @f13-rn3
  Cenário: O período anterior tem a mesma duração e termina no dia anterior
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então o período anterior vai de "2026-10-18" a "2026-10-31"

  @f13-rn3
  Cenário: Variação de pedidos, receita e ticket médio
    Dado um pedido concluído em "2026-11-09" por "entrega" com desconto "0.00" e os itens "Clássico:1:600.00"
    E um pedido concluído em "2026-11-10" por "entrega" com desconto "0.00" e os itens "Clássico:1:600.00"
    E um pedido concluído em "2026-11-03" por "entrega" com desconto "0.00" e os itens "Clássico:1:1000.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-08" a "2026-11-14"
    Então o período anterior vai de "2026-11-01" a "2026-11-07"
    E a variação de pedidos é "+100,0%"
    E a variação da receita é "+20,0%"
    E a variação do ticket médio é "-40,0%"

  @f13-rn3
  Cenário: A variação arredonda para uma casa decimal, metade para cima
    Dado um pedido concluído em "2026-11-09" por "entrega" com desconto "0.00" e os itens "Clássico:1:1000.00"
    E um pedido concluído em "2026-11-03" por "entrega" com desconto "0.00" e os itens "Clássico:1:3000.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-08" a "2026-11-14"
    Então a variação da receita é "-66,7%"

  @f13-rn3
  Cenário: Período anterior sem vendas não tem base de comparação
    Dado um pedido concluído em "2026-11-09" por "entrega" com desconto "0.00" e os itens "Clássico:1:600.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-08" a "2026-11-14"
    Então a variação de pedidos é "sem base de comparação"
    E a variação da receita é "sem base de comparação"
    E a variação do ticket médio é "sem base de comparação"

  # ---------- RN 4: ranking de produtos por participação ----------

  @f13-rn4
  Cenário: Ranking ordenado pela receita bruta com a participação de cada produto
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:6:100.00;Duplo:1:250.00"
    E um pedido concluído em "2026-11-03" por "entrega" com desconto "0.00" e os itens "Batata:2:50.00;Salada:1:50.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então o ranking tem 4 produtos
    E o produto 1 do ranking é "Clássico" com receita "600,00" e participação "60,0%"
    E o produto 2 do ranking é "Duplo" com receita "250,00" e participação "25,0%"
    E o produto 3 do ranking é "Batata" com receita "100,00" e participação "10,0%"
    E o produto 4 do ranking é "Salada" com receita "50,00" e participação "5,0%"

  @f13-rn4
  Cenário: Em empate de receita vence a maior quantidade e depois o nome
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Zebra:2:50.00;Alfa:1:100.00;Beta:4:25.00;Gama:1:100.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então o produto 1 do ranking é "Beta" com receita "100,00" e participação "25,0%"
    E o produto 2 do ranking é "Zebra" com receita "100,00" e participação "25,0%"
    E o produto 3 do ranking é "Alfa" com receita "100,00" e participação "25,0%"
    E o produto 4 do ranking é "Gama" com receita "100,00" e participação "25,0%"

  @f13-rn4
  Cenário: O ranking mostra só os N primeiros, mas a participação usa a receita de todos
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:6:100.00;Duplo:1:250.00;Batata:2:50.00;Salada:1:50.00"
    E o gestor "marcos" configura o ranking para 2 produtos
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então o ranking tem 2 produtos
    E o produto 2 do ranking é "Duplo" com receita "250,00" e participação "25,0%"

  @f13-rn4
  Cenário: Sem vendas o ranking fica vazio
    Quando o gestor "marcos" gera o relatório de "2026-09-01" a "2026-09-14"
    Então o ranking tem 0 produtos

  # ---------- RN 5: vendas por dia da semana ----------

  @f13-rn5
  Cenário: A média conta os dias sem venda e destaca o melhor dia
    Dado um pedido concluído em "2026-11-07" por "entrega" com desconto "0.00" e os itens "Clássico:1:900.00"
    E um pedido concluído em "2026-11-14" por "entrega" com desconto "0.00" e os itens "Clássico:1:1000.00"
    E um pedido concluído em "2026-11-01" por "entrega" com desconto "0.00" e os itens "Clássico:1:650.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-14"
    Então a média de "sábado" é "950,00" em 2 ocorrências
    E a média de "domingo" é "325,00" em 2 ocorrências
    E a média de "segunda" é "0,00" em 2 ocorrências
    E o melhor dia é "sábado"

  @f13-rn5
  Cenário: Em empate o melhor dia é o que vem primeiro na semana
    Dado um pedido concluído em "2026-11-01" por "entrega" com desconto "0.00" e os itens "Clássico:1:100.00"
    E um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:100.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-01" a "2026-11-07"
    Então o melhor dia é "domingo"

  @f13-rn5
  Cenário: Dia que não ocorre no período não entra no melhor dia
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:100.00"
    Quando o gestor "marcos" gera o relatório de "2026-11-02" a "2026-11-04"
    Então a média de "quinta" é "0,00" em 0 ocorrências
    E o melhor dia é "segunda"

  @f13-rn5
  Cenário: Sem vendas não há melhor dia
    Quando o gestor "marcos" gera o relatório de "2026-09-01" a "2026-09-14"
    Então não há melhor dia

  # ---------- RN 6: salvar relatório ----------

  @f13-rn6
  Cenário: O gestor salva o relatório gerado
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "10.00" e os itens "Clássico:2:28.00;Batata:1:14.00"
    Quando o gestor "marcos" salva o relatório "Primeira quinzena" de "2026-11-01" a "2026-11-14"
    Então a operação termina sem recusa
    E a unidade tem 1 relatórios salvos
    E o relatório salvo "Primeira quinzena" guarda 1 pedidos e receita líquida "60,00"
    E o relatório salvo "Primeira quinzena" guarda o ranking com 2 produtos

  @f13-rn6
  Cenário: Pedidos novos não alteram um relatório já salvo
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    E o gestor "marcos" salva o relatório "Primeira quinzena" de "2026-11-01" a "2026-11-14"
    E um pedido concluído em "2026-11-05" por "entrega" com desconto "0.00" e os itens "Duplo:1:36.00"
    Quando o gestor "marcos" abre o relatório "Primeira quinzena"
    Então o relatório aberto mostra 1 pedidos e receita líquida "28,00"

  @f13-rn6
  Cenário: O nome é único na unidade, sem diferenciar maiúsculas
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    E o gestor "marcos" salva o relatório "Outubro completo" de "2026-11-01" a "2026-11-14"
    Quando o gestor "marcos" salva o relatório "outubro COMPLETO" de "2026-11-01" a "2026-11-14"
    Então a operação é recusada com "já existe um relatório com este nome"
    E a unidade tem 1 relatórios salvos

  @f13-rn6
  Cenário: Outra unidade pode usar o mesmo nome
    Dado a unidade "centro" com o gestor "paula"
    E um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    E um pedido concluído em "2026-11-02" na unidade "centro" por "entrega" com desconto "0.00" e os itens "Duplo:1:36.00"
    E o gestor "marcos" salva o relatório "Outubro completo" de "2026-11-01" a "2026-11-14"
    Quando o gestor "paula" salva o relatório "Outubro completo" de "2026-11-01" a "2026-11-14"
    Então a operação termina sem recusa

  @f13-rn6
  Esquema do Cenário: Nome fora do tamanho ou só com espaços é recusado
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    Quando o gestor "marcos" salva o relatório "<nome>" de "2026-11-01" a "2026-11-14"
    Então a operação é recusada com "<mensagem>"

    Exemplos:
      | nome                                                          | mensagem                                          |
      | ab                                                            | o nome do relatório deve ter de 3 a 60 caracteres |
      | aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa | o nome do relatório deve ter de 3 a 60 caracteres |
      |                                                               | o nome do relatório não pode conter apenas espaços |

  @f13-rn6
  Cenário: Relatório sem pedidos no período não pode ser salvo
    Quando o gestor "marcos" salva o relatório "Setembro" de "2026-09-01" a "2026-09-14"
    Então a operação é recusada com "relatório sem pedidos no período não pode ser salvo"
    E a unidade tem 0 relatórios salvos

  @f13-rn6
  Cenário: Cada unidade guarda no máximo 30 relatórios
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    E a unidade já tem 30 relatórios salvos
    Quando o gestor "marcos" salva o relatório "Mais um" de "2026-11-01" a "2026-11-14"
    Então a operação é recusada com "a unidade já tem 30 relatórios salvos; exclua um para salvar outro"
    E a unidade tem 30 relatórios salvos

  @f13-rn6
  Cenário: Quem não é gestor não salva relatório
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    Quando o gestor "carla" salva o relatório "Primeira quinzena" de "2026-11-01" a "2026-11-14"
    Então a operação é recusada com "só o gestor da unidade pode consultar o relatório de vendas"

  # ---------- RN 7: consultar e excluir relatórios salvos ----------

  @f13-rn7
  Cenário: A lista mostra do mais recente para o mais antigo
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    E o gestor "marcos" salva o relatório "Mais antigo" de "2026-11-01" a "2026-11-14"
    E passa um minuto
    E o gestor "marcos" salva o relatório "Mais novo" de "2026-11-01" a "2026-11-14"
    Quando o gestor "marcos" lista os relatórios
    Então a lista mostra "Mais novo" antes de "Mais antigo"

  @f13-rn7
  Cenário: O gestor só vê os relatórios da própria unidade
    Dado a unidade "centro" com o gestor "paula"
    E um pedido concluído em "2026-11-02" na unidade "centro" por "entrega" com desconto "0.00" e os itens "Duplo:1:36.00"
    E o gestor "paula" salva o relatório "Do centro" de "2026-11-01" a "2026-11-14"
    Quando o gestor "marcos" lista os relatórios
    Então a lista tem 0 relatórios
    Quando o gestor "marcos" abre o relatório "Do centro"
    Então a operação é recusada com "relatório não encontrado"

  @f13-rn7
  Cenário: Excluir apaga só o relatório, nunca os pedidos
    Dado um pedido concluído em "2026-11-02" por "entrega" com desconto "0.00" e os itens "Clássico:1:28.00"
    E o gestor "marcos" salva o relatório "Primeira quinzena" de "2026-11-01" a "2026-11-14"
    Quando o gestor "marcos" exclui o relatório "Primeira quinzena"
    Então a operação termina sem recusa
    E a unidade tem 0 relatórios salvos
    E a unidade continua com 1 pedidos concluídos

  @f13-rn7
  Cenário: Quem não é gestor não lista nem exclui
    Quando o gestor "carla" lista os relatórios
    Então a operação é recusada com "só o gestor da unidade pode consultar o relatório de vendas"
