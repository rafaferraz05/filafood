package br.edu.cesar.filafood.dominio.vendas;

import java.math.BigDecimal;

/** Linha do ranking (F13 RN 4): participação em % da receita bruta total, uma casa decimal. */
public record ItemDoRanking(int posicao, String produtoId, String produto, int quantidade,
        BigDecimal receitaBruta, BigDecimal participacao) {
}
