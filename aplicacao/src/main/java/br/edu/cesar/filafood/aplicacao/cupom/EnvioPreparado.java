package br.edu.cesar.filafood.aplicacao.cupom;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.pedido.PedidoMontado;
import br.edu.cesar.filafood.dominio.cupom.total.TotalDoPedido;
import br.edu.cesar.filafood.dominio.entrega.Coordenada;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;

/**
 * Envio conferido pela F10 e pela F11 e ainda não gravado: a montagem com o preço do momento, o
 * cupom, os valores, a coordenada da entrega e o pedido como a cozinha o recebe, com o prazo.
 */
public record EnvioPreparado(String pedidoId, PedidoMontado montado, Optional<String> cupom, TotalDoPedido total,
        Optional<Coordenada> coordenada, PedidoNaCozinha naCozinha, boolean clienteTemPedidoAnterior,
        LocalDate hoje, Instant agora) {
}
