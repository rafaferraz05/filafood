package br.edu.cesar.filafood.dominio.cupom.uso;

import java.math.BigDecimal;

/**
 * O pedido como a aplicação do cupom o enxerga (RN 3): de quem é, em que unidade, o subtotal e se o
 * cliente já tem pedido anterior fora dos estados recusado e cancelado.
 *
 * @param pedidoId vazio enquanto o cliente só confere o cupom, antes de enviar
 */
public record PedidoParaCupom(String pedidoId, String clienteId, String unidadeId, BigDecimal subtotal,
        boolean clienteTemPedidoAnterior) {
}
