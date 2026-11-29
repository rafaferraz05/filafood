package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.recorrencia;

import jakarta.persistence.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "recorrencia_ocorrencia")
public class OcorrenciaRecorrenteJpa {
    @Embeddable
    public static class Id implements Serializable {
        @Column(name = "plano_id", length = 100) String planoId;
        @Column(name = "data") LocalDate data;
        public Id() {}
        Id(String planoId, LocalDate data) { this.planoId = planoId; this.data = data; }
        @Override public boolean equals(Object o) {
            return o instanceof Id other && Objects.equals(planoId, other.planoId) && Objects.equals(data, other.data);
        }
        @Override public int hashCode() { return Objects.hash(planoId, data); }
    }
    @EmbeddedId Id id;
    @MapsId("planoId") @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plano_id", nullable = false) PlanoRecorrenteJpa plano;
    @Column(nullable = false, length = 30) String estado;
    @Column(name = "registrada_em", nullable = false) Instant registradaEm;
    @Column(name = "total_produtos", nullable = false, precision = 19, scale = 2) BigDecimal totalProdutos;
    @Column(length = 300) String motivo;
    @Column(name = "pedido_id", length = 100) String pedidoId;
    @ElementCollection
    @CollectionTable(name = "recorrencia_preco", joinColumns = {
            @JoinColumn(name = "plano_id", referencedColumnName = "plano_id"),
            @JoinColumn(name = "data", referencedColumnName = "data") })
    @MapKeyColumn(name = "produto_id", length = 100)
    @Column(name = "preco_unitario", nullable = false, precision = 19, scale = 2)
    Map<String, BigDecimal> precos = new TreeMap<>();
    protected OcorrenciaRecorrenteJpa() {}
}
