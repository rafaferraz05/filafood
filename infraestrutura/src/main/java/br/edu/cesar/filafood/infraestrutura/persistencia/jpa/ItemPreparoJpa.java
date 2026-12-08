package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Item de preparo do pedido (F11 RN 2 e RN 5): produto, quantidade, estação e tempo gravados na
 * chegada, e a hora em que a estação o marcou pronto.
 */
@Embeddable
public class ItemPreparoJpa {

    @Column(nullable = false)
    private UUID id;

    @Column(name = "produto_id", nullable = false)
    private UUID produtoId;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false)
    private int quantidade;

    @Column(name = "estacao_id", nullable = false)
    private UUID estacaoId;

    @Column(name = "nome_estacao", nullable = false, length = 40)
    private String nomeEstacao;

    @Column(name = "tempo_unitario_minutos", nullable = false)
    private int tempoUnitarioMinutos;

    @Column(nullable = false)
    private int posicao;

    @Column(name = "pronto_em")
    private Instant prontoEm;

    protected ItemPreparoJpa() {
    }

    public ItemPreparoJpa(UUID id, UUID produtoId, String nome, int quantidade, UUID estacaoId, String nomeEstacao,
            int tempoUnitarioMinutos, int posicao, Instant prontoEm) {
        this.id = id;
        this.produtoId = produtoId;
        this.nome = nome;
        this.quantidade = quantidade;
        this.estacaoId = estacaoId;
        this.nomeEstacao = nomeEstacao;
        this.tempoUnitarioMinutos = tempoUnitarioMinutos;
        this.posicao = posicao;
        this.prontoEm = prontoEm;
    }

    public UUID id() {
        return id;
    }

    public UUID produtoId() {
        return produtoId;
    }

    public String nome() {
        return nome;
    }

    public int quantidade() {
        return quantidade;
    }

    public UUID estacaoId() {
        return estacaoId;
    }

    public String nomeEstacao() {
        return nomeEstacao;
    }

    public int tempoUnitarioMinutos() {
        return tempoUnitarioMinutos;
    }

    public int posicao() {
        return posicao;
    }

    public Instant prontoEm() {
        return prontoEm;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof ItemPreparoJpa item && Objects.equals(id, item.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
