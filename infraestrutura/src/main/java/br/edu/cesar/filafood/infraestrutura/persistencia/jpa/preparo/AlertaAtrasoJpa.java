package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Entidade JPA do alerta de atraso (F11 RN 6). Gravado uma vez por pedido e nunca alterado. */
@Entity
@Table(name = "alerta_atraso")
public class AlertaAtrasoJpa {

    @Id
    private UUID id;

    @Column(name = "pedido_id", nullable = false)
    private UUID pedidoId;

    @Column(name = "unidade_id", nullable = false)
    private UUID unidadeId;

    @Column(name = "registrado_em", nullable = false)
    private Instant registradoEm;

    @Column(name = "atraso_minutos", nullable = false)
    private int atrasoMinutos;

    @Column(name = "estacao_id")
    private UUID estacaoId;

    @Column(name = "nome_estacao", nullable = false, length = 40)
    private String nomeEstacao;

    @Column(name = "carga_minutos", nullable = false)
    private int cargaMinutos;

    protected AlertaAtrasoJpa() {
    }

    AlertaAtrasoJpa(UUID id, UUID pedidoId, UUID unidadeId, Instant registradoEm, int atrasoMinutos, UUID estacaoId,
            String nomeEstacao, int cargaMinutos) {
        this.id = id;
        this.pedidoId = pedidoId;
        this.unidadeId = unidadeId;
        this.registradoEm = registradoEm;
        this.atrasoMinutos = atrasoMinutos;
        this.estacaoId = estacaoId;
        this.nomeEstacao = nomeEstacao;
        this.cargaMinutos = cargaMinutos;
    }

    UUID id() {
        return id;
    }

    UUID pedidoId() {
        return pedidoId;
    }

    UUID unidadeId() {
        return unidadeId;
    }

    Instant registradoEm() {
        return registradoEm;
    }

    int atrasoMinutos() {
        return atrasoMinutos;
    }

    UUID estacaoId() {
        return estacaoId;
    }

    String nomeEstacao() {
        return nomeEstacao;
    }

    int cargaMinutos() {
        return cargaMinutos;
    }
}
