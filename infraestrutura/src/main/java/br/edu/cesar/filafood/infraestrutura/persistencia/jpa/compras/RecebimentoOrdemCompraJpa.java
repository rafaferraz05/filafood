package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.compras;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Recebimento registrado (RN 6): só é inserido, nunca alterado. */
@Entity
@Table(name = "recebimento_ordem_compra")
public class RecebimentoOrdemCompraJpa {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_id", nullable = false, updatable = false)
    private OrdemCompraJpa ordem;

    @Column(name = "item_id", nullable = false, updatable = false)
    private UUID itemId;

    @Column(name = "insumo_id", nullable = false, updatable = false)
    private UUID insumoId;

    @Column(name = "quantidade", precision = 12, scale = 3, nullable = false, updatable = false)
    private BigDecimal quantidade;

    @Column(name = "custo_unitario", precision = 12, scale = 2, nullable = false, updatable = false)
    private BigDecimal custoUnitario;

    @Column(name = "registrado_em", nullable = false, updatable = false)
    private Instant registradoEm;

    protected RecebimentoOrdemCompraJpa() {
    }

    public RecebimentoOrdemCompraJpa(UUID id, OrdemCompraJpa ordem, UUID itemId, UUID insumoId,
            BigDecimal quantidade, BigDecimal custoUnitario, Instant registradoEm) {
        this.id = id;
        this.ordem = ordem;
        this.itemId = itemId;
        this.insumoId = insumoId;
        this.quantidade = quantidade;
        this.custoUnitario = custoUnitario;
        this.registradoEm = registradoEm;
    }

    public UUID getId() { return id; }
    public UUID getItemId() { return itemId; }
    public UUID getInsumoId() { return insumoId; }
    public BigDecimal getQuantidade() { return quantidade; }
    public BigDecimal getCustoUnitario() { return custoUnitario; }
    public Instant getRegistradoEm() { return registradoEm; }
}
