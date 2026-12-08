package br.edu.cesar.filafood.dominio.preparo.fila;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;

/**
 * Item do pedido como a cozinha o enxerga: produto, quantidade, estação e tempo de preparo gravados
 * na chegada do pedido (RN 2). Fica pendente até a sua estação marcá-lo pronto (RN 5). Mudar a
 * configuração do produto depois não altera o item.
 */
public class ItemDePreparo {

    private final UUID id;
    private final String produtoId;
    private final String nome;
    private final int quantidade;
    private final EstacaoId estacaoId;
    private final String nomeDaEstacao;
    private final int tempoUnitarioMinutos;
    private Instant prontoEm;

    public ItemDePreparo(UUID id, String produtoId, String nome, int quantidade, EstacaoId estacaoId,
            String nomeDaEstacao, int tempoUnitarioMinutos) {
        if (id == null || estacaoId == null) {
            throw new IllegalArgumentException("o item de preparo exige id e estação");
        }
        if (quantidade <= 0) {
            throw new RegraDeNegocioException("a quantidade deve ser maior que zero");
        }
        if (tempoUnitarioMinutos <= 0) {
            throw new RegraDeNegocioException("o tempo de preparo deve ser maior que zero");
        }
        this.id = id;
        this.produtoId = produtoId;
        this.nome = nome == null ? "" : nome;
        this.quantidade = quantidade;
        this.estacaoId = estacaoId;
        this.nomeDaEstacao = nomeDaEstacao == null ? "" : nomeDaEstacao;
        this.tempoUnitarioMinutos = tempoUnitarioMinutos;
    }

    public static ItemDePreparo reconstituir(UUID id, String produtoId, String nome, int quantidade,
            EstacaoId estacaoId, String nomeDaEstacao, int tempoUnitarioMinutos, Instant prontoEm) {
        ItemDePreparo item = new ItemDePreparo(id, produtoId, nome, quantidade, estacaoId, nomeDaEstacao,
                tempoUnitarioMinutos);
        item.prontoEm = prontoEm;
        return item;
    }

    /** Tempo de preparo do item: o tempo unitário vezes a quantidade, em minutos. */
    public int tempoTotalMinutos() {
        return tempoUnitarioMinutos * quantidade;
    }

    void marcarPronto(Instant em) {
        if (prontoEm != null) {
            throw new RegraDeNegocioException("o item já está pronto");
        }
        prontoEm = em;
    }

    public boolean isPronto() {
        return prontoEm != null;
    }

    public UUID id() {
        return id;
    }

    public String produtoId() {
        return produtoId;
    }

    public String nome() {
        return nome;
    }

    public int quantidade() {
        return quantidade;
    }

    public EstacaoId estacaoId() {
        return estacaoId;
    }

    public String nomeDaEstacao() {
        return nomeDaEstacao;
    }

    public int tempoUnitarioMinutos() {
        return tempoUnitarioMinutos;
    }

    public Optional<Instant> prontoEm() {
        return Optional.ofNullable(prontoEm);
    }
}
