package br.edu.cesar.filafood.aplicacao.cupom;

import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.total.TotalDoPedido;

/**
 * Indicadores da tela do pedido antes do envio (F10 RN 3 e RN 4): os valores com a taxa estimada, o
 * cupom aceito ou o motivo da recusa e o aviso de entrega fora das zonas. Nada é gravado.
 *
 * @param taxaEstimada {@code true} quando o endereço foi localizado numa zona da unidade; sem isso a
 *                     taxa só é conhecida no despacho
 */
public record ResumoDoPedido(TotalDoPedido valores, Optional<String> cupomAceito, Optional<String> recusaDoCupom,
        Optional<String> avisoDeEntrega, boolean taxaEstimada) {
}
