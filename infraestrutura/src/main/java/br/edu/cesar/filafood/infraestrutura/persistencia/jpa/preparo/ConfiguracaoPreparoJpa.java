package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.io.Serializable;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/** Entidade JPA da configuração de preparo (F11 RN 2): uma por produto e unidade. */
@Entity
@Table(name = "configuracao_preparo")
@IdClass(ConfiguracaoPreparoJpa.Chave.class)
public class ConfiguracaoPreparoJpa {

    @Id
    @Column(name = "unidade_id")
    private UUID unidadeId;

    @Id
    @Column(name = "produto_id")
    private UUID produtoId;

    @Column(name = "estacao_id", nullable = false)
    private UUID estacaoId;

    @Column(name = "tempo_minutos", nullable = false)
    private int tempoMinutos;

    protected ConfiguracaoPreparoJpa() {
    }

    ConfiguracaoPreparoJpa(UUID unidadeId, UUID produtoId) {
        this.unidadeId = unidadeId;
        this.produtoId = produtoId;
    }

    void atualizar(UUID estacaoId, int tempoMinutos) {
        this.estacaoId = estacaoId;
        this.tempoMinutos = tempoMinutos;
    }

    UUID unidadeId() {
        return unidadeId;
    }

    UUID produtoId() {
        return produtoId;
    }

    UUID estacaoId() {
        return estacaoId;
    }

    int tempoMinutos() {
        return tempoMinutos;
    }

    /** Chave composta: unidade e produto. */
    public record Chave(UUID unidadeId, UUID produtoId) implements Serializable {

        public Chave() {
            this(null, null);
        }
    }
}
