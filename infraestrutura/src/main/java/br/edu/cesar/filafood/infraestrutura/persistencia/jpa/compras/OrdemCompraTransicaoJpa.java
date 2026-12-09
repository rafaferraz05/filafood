package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.compras;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "ordem_compra_transicao")
public class OrdemCompraTransicaoJpa {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_id", nullable = false, updatable = false)
    private OrdemCompraJpa ordem;

    @Column(name = "estado", length = 30, nullable = false, updatable = false)
    private String estado;

    @Column(name = "em", nullable = false, updatable = false)
    private Instant em;

    protected OrdemCompraTransicaoJpa() {
    }

    public OrdemCompraTransicaoJpa(UUID id, OrdemCompraJpa ordem, String estado, Instant em) {
        this.id = id;
        this.ordem = ordem;
        this.estado = estado;
        this.em = em;
    }

    public UUID getId() { return id; }
    public String getEstado() { return estado; }
    public Instant getEm() { return em; }
}
