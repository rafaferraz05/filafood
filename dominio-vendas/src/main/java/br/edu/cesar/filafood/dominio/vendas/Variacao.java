package br.edu.cesar.filafood.dominio.vendas;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * F13 RN 3: (atual − anterior) ÷ anterior × 100, com uma casa decimal, metade para cima.
 * {@code percentual} nulo significa "sem base de comparação".
 */
public record Variacao(BigDecimal percentual) {

    public static Variacao de(BigDecimal atual, BigDecimal anterior) {
        if (atual == null || anterior == null || anterior.signum() == 0) {
            return new Variacao(null);
        }
        var pct = atual.subtract(anterior).multiply(BigDecimal.valueOf(100)).divide(anterior, 1, RoundingMode.HALF_UP);
        return new Variacao(pct);
    }

    public boolean semBase() {
        return percentual == null;
    }
}
