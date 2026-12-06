package br.edu.cesar.filafood.dominio.vendas;

import java.util.List;

/** Tudo que a tela do painel mostra para um período, unidade e modalidade. */
public record PainelDeVendas(String unidadeId, Periodo periodo, Modalidade modalidade, Indicadores indicadores,
        Comparacao comparacao, List<ItemDoRanking> ranking, VendasPorDiaDaSemana porDiaDaSemana) {
}
