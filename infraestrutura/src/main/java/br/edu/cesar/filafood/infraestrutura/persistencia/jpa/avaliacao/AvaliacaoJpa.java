package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.avaliacao;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import br.edu.cesar.filafood.dominio.avaliacao.Avaliacao;
import br.edu.cesar.filafood.dominio.avaliacao.AvaliacaoId;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

/** Avaliação do pedido (F12). Imutável depois de registrada; os produtos são os do pedido no momento. */
@Entity
@Table(name = "avaliacao")
public class AvaliacaoJpa {

    @Id
    @Column(length = 100)
    private String id;

    @Column(name = "pedido_id", nullable = false, length = 100, updatable = false)
    private String pedidoId;

    @Column(name = "cliente_id", nullable = false, length = 100, updatable = false)
    private String clienteId;

    @Column(name = "unidade_id", nullable = false, length = 100, updatable = false)
    private String unidadeId;

    @Column(nullable = false, updatable = false)
    private int nota;

    @Column(length = 500, updatable = false)
    private String comentario;

    @Column(name = "registrada_em", nullable = false, updatable = false)
    private Instant registradaEm;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "avaliacao_produto", joinColumns = @JoinColumn(name = "avaliacao_id"))
    @Column(name = "produto_id", nullable = false, length = 100)
    private List<String> produtos = new ArrayList<>();

    protected AvaliacaoJpa() {
    }

    AvaliacaoJpa(Avaliacao avaliacao) {
        id = avaliacao.getId().toString();
        pedidoId = avaliacao.getPedidoId();
        clienteId = avaliacao.getClienteId();
        unidadeId = avaliacao.getUnidadeId();
        nota = avaliacao.getNota().valor();
        comentario = avaliacao.getComentario();
        registradaEm = avaliacao.getRegistradaEm();
        produtos.addAll(avaliacao.getProdutos());
    }

    Avaliacao paraDominio() {
        return Avaliacao.reconstituir(new AvaliacaoId(java.util.UUID.fromString(id)), pedidoId, clienteId,
                unidadeId, List.copyOf(produtos), nota, comentario, registradaEm);
    }
}
