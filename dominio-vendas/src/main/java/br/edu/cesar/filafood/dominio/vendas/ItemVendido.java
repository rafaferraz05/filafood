package br.edu.cesar.filafood.dominio.vendas;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Item de um pedido contado. O preço é o gravado no item, nunca o vigente (docs/dominio.md). */
public record ItemVendido(String produtoId, String produto, int quantidade, BigDecimal precoUnitario) {

    /** Receita bruta do produto: preço unitário gravado × quantidade, sem ratear o desconto. */
    public BigDecimal receitaBruta() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade)).setScale(2, RoundingMode.HALF_UP);
    }
}
