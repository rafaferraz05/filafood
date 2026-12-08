package br.edu.cesar.filafood.dominio.cupom.validacao;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fatos que a validação do cupom confere (RN 3), consultados pela aplicação na hora de aplicar.
 *
 * @param usosDoCupom usos ainda não liberados do cupom, em toda a rede
 * @param usosDoCliente usos ainda não liberados do cupom por este cliente
 * @param clienteTemPedidoAnterior se o cliente tem pedido fora dos estados recusado e cancelado
 */
public record ContextoDaValidacao(LocalDate hoje, String unidadeId, BigDecimal subtotal, long usosDoCupom,
        long usosDoCliente, boolean clienteTemPedidoAnterior) {
}
