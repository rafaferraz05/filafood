package br.edu.cesar.filafood.dominio.fidelidade;

import java.time.Instant;
import java.util.Objects;

/** Fotografia imutável; somente a conta altera seu ciclo de vida nesta fatia. */
public record Resgate(String id, OfertaDaRecompensa oferta, Estado estado, Instant confirmadoEm,
        String pedidoId) {
    public enum Estado { PENDENTE, VINCULADO, ENTREGUE, CANCELADO }
    public Resgate(String id, OfertaDaRecompensa oferta, Estado estado, Instant confirmadoEm) {
        this(id, oferta, estado, confirmadoEm, null);
    }
    public Resgate {
        id = Validacao.texto(id, "informe o identificador do resgate");
        Objects.requireNonNull(oferta);
        Objects.requireNonNull(estado);
        Objects.requireNonNull(confirmadoEm);
        if (estado == Estado.VINCULADO || estado == Estado.ENTREGUE) {
            pedidoId = Validacao.texto(pedidoId, "informe o pedido do resgate");
        } else {
            Validacao.exigir(pedidoId == null, "resgate sem vínculo não pode guardar pedido");
        }
    }

    Resgate cancelado() { return new Resgate(id, oferta, Estado.CANCELADO, confirmadoEm); }
}
