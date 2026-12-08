package br.edu.cesar.filafood.dominio.cupom.uso;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;

/**
 * Uso do cupom: o pedido que aplicou o cupom (RN 3). Conta nos limites enquanto não for liberado; é
 * liberado quando o pedido é recusado ou cancelado antes de concluído (RN 6). Um pedido tem no
 * máximo um uso.
 */
public class UsoDoCupom {

    private final UUID id;
    private final CupomId cupomId;
    private final String pedidoId;
    private final String clienteId;
    private final Instant registradoEm;
    private Instant liberadoEm;

    public UsoDoCupom(UUID id, CupomId cupomId, String pedidoId, String clienteId, Instant registradoEm) {
        if (id == null || cupomId == null || registradoEm == null) {
            throw new IllegalArgumentException("o uso do cupom exige id, cupom e data");
        }
        if (pedidoId == null || pedidoId.isBlank()) {
            throw new IllegalArgumentException("o uso do cupom exige o pedido");
        }
        if (clienteId == null || clienteId.isBlank()) {
            throw new IllegalArgumentException("o uso do cupom exige o cliente");
        }
        this.id = id;
        this.cupomId = cupomId;
        this.pedidoId = pedidoId;
        this.clienteId = clienteId;
        this.registradoEm = registradoEm;
    }

    public static UsoDoCupom reconstituir(UUID id, CupomId cupomId, String pedidoId, String clienteId,
            Instant registradoEm, Instant liberadoEm) {
        UsoDoCupom uso = new UsoDoCupom(id, cupomId, pedidoId, clienteId, registradoEm);
        uso.liberadoEm = liberadoEm;
        return uso;
    }

    /** Liberar é idempotente na intenção, mas não se libera duas vezes o mesmo uso. */
    public void liberar(Instant em) {
        if (liberadoEm != null) {
            throw new RegraDeNegocioException("o uso do cupom já foi liberado");
        }
        liberadoEm = em;
    }

    public boolean isAtivo() {
        return liberadoEm == null;
    }

    public UUID id() {
        return id;
    }

    public CupomId cupomId() {
        return cupomId;
    }

    public String pedidoId() {
        return pedidoId;
    }

    public String clienteId() {
        return clienteId;
    }

    public Instant registradoEm() {
        return registradoEm;
    }

    public Optional<Instant> liberadoEm() {
        return Optional.ofNullable(liberadoEm);
    }
}
