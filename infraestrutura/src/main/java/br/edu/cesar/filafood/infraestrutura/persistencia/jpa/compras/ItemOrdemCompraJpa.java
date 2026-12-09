package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.compras;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "item_ordem_compra")
public class ItemOrdemCompraJpa {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_id", nullable = false)
    private OrdemCompraJpa ordem;

    @Column(name = "insumo_id", nullable = false)
    private UUID insumoId;

    @Column(name = "quantidade", precision = 12, scale = 3, nullable = false)
    private BigDecimal quantidade;

    @Column(name = "preco_unitario", precision = 12, scale = 2, nullable = false)
    private BigDecimal precoUnitario;

    @Column(name = "quantidade_recebida", precision = 12, scale = 3, nullable = false)
    private BigDecimal quantidadeRecebida;

    protected ItemOrdemCompraJpa() {
    }

    public ItemOrdemCompraJpa(UUID id, OrdemCompraJpa ordem, UUID insumoId, BigDecimal quantidade,
            BigDecimal precoUnitario, BigDecimal quantidadeRecebida) {
        this.id = id;
        this.ordem = ordem;
        this.insumoId = insumoId;
        this.quantidade = quantidade;
        this.precoUnitario = precoUnitario;
        this.quantidadeRecebida = quantidadeRecebida;
    }

    /** O preço unitário não é atualizado: fica o gravado na criação (RN 5). */
    void atualizar(BigDecimal quantidade, BigDecimal quantidadeRecebida) {
        this.quantidade = quantidade;
        this.quantidadeRecebida = quantidadeRecebida;
    }

    public UUID getId() { return id; }
    public UUID getInsumoId() { return insumoId; }
    public BigDecimal getQuantidade() { return quantidade; }
    public BigDecimal getPrecoUnitario() { return precoUnitario; }
    public BigDecimal getQuantidadeRecebida() { return quantidadeRecebida; }
}
