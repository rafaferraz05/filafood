package br.edu.cesar.filafood.dominio.cupom.pedido;

import java.time.Instant;

/**
 * Uma transição do pedido, com data e hora (RN 5). O motivo acompanha a recusa e o cancelamento.
 * Transição é append-only: não se edita nem se remove.
 */
public record TransicaoDoPedido(EstadoDoPedido estado, Instant em, String motivo) {

    public TransicaoDoPedido {
        if (estado == null) {
            throw new IllegalArgumentException("o estado da transição é obrigatório");
        }
        if (em == null) {
            throw new IllegalArgumentException("a data e hora da transição são obrigatórias");
        }
        motivo = motivo == null ? "" : motivo.strip();
    }
}
