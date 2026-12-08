package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.cupom;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Entidade JPA do uso do cupom (F10 RN 3 e RN 6). Um pedido tem no máximo um uso. */
@Entity
@Table(name = "uso_cupom")
public class UsoCupomJpa {

    @Id
    private UUID id;

    @Column(name = "cupom_id", nullable = false)
    private UUID cupomId;

    @Column(name = "pedido_id", nullable = false)
    private UUID pedidoId;

    @Column(name = "cliente_id", nullable = false)
    private UUID clienteId;

    @Column(name = "registrado_em", nullable = false)
    private Instant registradoEm;

    @Column(name = "liberado_em")
    private Instant liberadoEm;

    protected UsoCupomJpa() {
    }

    UsoCupomJpa(UUID id, UUID cupomId, UUID pedidoId, UUID clienteId, Instant registradoEm) {
        this.id = id;
        this.cupomId = cupomId;
        this.pedidoId = pedidoId;
        this.clienteId = clienteId;
        this.registradoEm = registradoEm;
    }

    void liberar(Instant em) {
        this.liberadoEm = em;
    }

    UUID id() {
        return id;
    }

    UUID cupomId() {
        return cupomId;
    }

    UUID pedidoId() {
        return pedidoId;
    }

    UUID clienteId() {
        return clienteId;
    }

    Instant registradoEm() {
        return registradoEm;
    }

    Instant liberadoEm() {
        return liberadoEm;
    }
}
