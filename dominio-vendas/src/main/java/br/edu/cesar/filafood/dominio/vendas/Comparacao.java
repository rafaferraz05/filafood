package br.edu.cesar.filafood.dominio.vendas;

import java.math.BigDecimal;

/** F13 RN 3: indicadores do período e do anterior, com a variação de cada um. */
public record Comparacao(Periodo periodoAnterior, Indicadores atual, Indicadores anterior, Variacao pedidos,
        Variacao receitaLiquida, Variacao ticketMedio) {

    public static Comparacao de(Periodo periodoAnterior, Indicadores atual, Indicadores anterior) {
        return new Comparacao(periodoAnterior, atual, anterior,
                Variacao.de(BigDecimal.valueOf(atual.pedidos()), BigDecimal.valueOf(anterior.pedidos())),
                Variacao.de(atual.receitaLiquida(), anterior.receitaLiquida()),
                Variacao.de(atual.ticketMedio(), anterior.ticketMedio()));
    }
}
