package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Produto e quantidade do pedido, com o nome observado no envio quando há cliente. */
@Entity
@Table(name = "item_pedido")
public class ItemPedidoJpa {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private PedidoJpa pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private ProdutoJpa produto;

    @Column(nullable = false)
    private int quantidade;

    @Column(name = "nome_produto", length = 120)
    private String nomeProduto;

    private Integer posicao;

    /** Preço unitário do momento da criação do pedido (F10 RN 2); não muda depois. */
    @Column(name = "preco_unitario", precision = 12, scale = 2)
    private BigDecimal precoUnitario;

    protected ItemPedidoJpa() {
    }

    public ItemPedidoJpa(UUID id, PedidoJpa pedido, ProdutoJpa produto, int quantidade) {
        this.id = id;
        this.pedido = pedido;
        this.produto = produto;
        this.quantidade = quantidade;
    }

    ItemPedidoJpa(PedidoJpa pedido, ProdutoJpa produto, int quantidade, String nomeProduto, int posicao) {
        this(UUID.randomUUID(), pedido, produto, quantidade);
        this.nomeProduto = nomeProduto;
        this.posicao = posicao;
    }

    String nomeProduto() { return nomeProduto; }

    Integer posicao() { return posicao; }

    public void gravarPreco(BigDecimal preco) {
        this.precoUnitario = preco;
    }

    public BigDecimal precoUnitario() {
        return precoUnitario;
    }

    public String nomeObservado() {
        return nomeProduto == null ? produto.nome() : nomeProduto;
    }

    public int posicaoOuZero() {
        return posicao == null ? 0 : posicao;
    }

    public UUID id() {
        return id;
    }

    public ProdutoJpa produto() {
        return produto;
    }

    public int quantidade() {
        return quantidade;
    }
}
