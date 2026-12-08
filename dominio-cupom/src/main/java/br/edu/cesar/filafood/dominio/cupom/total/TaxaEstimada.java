package br.edu.cesar.filafood.dominio.cupom.total;

import java.math.BigDecimal;

/**
 * Taxa de entrega estimada para um valor do pedido, pela zona do endereço (F2 RN 3). A F10 só pede
 * o número: a regra da zona continua sendo da entrega, e a aplicação a fornece.
 */
@FunctionalInterface
public interface TaxaEstimada {

    BigDecimal paraValorDoPedido(BigDecimal valorDoPedido);
}
