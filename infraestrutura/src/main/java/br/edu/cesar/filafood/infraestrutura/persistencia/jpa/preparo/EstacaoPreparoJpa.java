package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Entidade JPA da estação de preparo (F11 RN 1). */
@Entity
@Table(name = "estacao_preparo")
public class EstacaoPreparoJpa {

    @Id
    private UUID id;

    @Column(name = "unidade_id", nullable = false)
    private UUID unidadeId;

    @Column(nullable = false, length = 40)
    private String nome;

    @Column(nullable = false)
    private int capacidade;

    @Column(nullable = false, length = 20)
    private String estado;

    @Version
    private long versao;

    protected EstacaoPreparoJpa() {
    }

    EstacaoPreparoJpa(UUID id, UUID unidadeId) {
        this.id = id;
        this.unidadeId = unidadeId;
    }

    void atualizar(String nome, int capacidade, String estado) {
        this.nome = nome;
        this.capacidade = capacidade;
        this.estado = estado;
    }

    UUID id() {
        return id;
    }

    UUID unidadeId() {
        return unidadeId;
    }

    String nome() {
        return nome;
    }

    int capacidade() {
        return capacidade;
    }

    String estado() {
        return estado;
    }
}
