package br.edu.cesar.filafood.dominio.cupom.total;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Valores do pedido (RN 4): subtotal, desconto, valor do pedido (subtotal menos desconto), taxa e
 * total. Na criação, a taxa é a estimada; depois do despacho, o total final usa a taxa gravada pela
 * entrega.
 */
public record TotalDoPedido(BigDecimal subtotal, BigDecimal desconto, BigDecimal valorDoPedido, BigDecimal taxa,
        BigDecimal total) {

    public TotalDoPedido {
        subtotal = escala(subtotal);
        desconto = escala(desconto);
        valorDoPedido = escala(valorDoPedido);
        taxa = escala(taxa);
        total = escala(total);
    }

    /** Total final: mesmo valor do pedido, com a taxa gravada no despacho no lugar da estimada. */
    public TotalDoPedido comTaxaDoDespacho(BigDecimal taxaGravada) {
        return new TotalDoPedido(subtotal, desconto, valorDoPedido, taxaGravada, valorDoPedido.add(taxaGravada));
    }

    private static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }
}
