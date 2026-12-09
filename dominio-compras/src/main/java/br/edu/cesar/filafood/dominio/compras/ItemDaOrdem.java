package br.edu.cesar.filafood.dominio.compras;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Item da ordem de compra (F7 RN 5): o insumo, a quantidade pedida e o preço unitário copiado do
 * catálogo na criação, que não muda depois. Acumula a quantidade já recebida (RN 6).
 */
public class ItemDaOrdem {

    private static final int ESCALA_DA_QUANTIDADE = 3;

    private final UUID id;
    private final UUID insumoId;
    private BigDecimal quantidade;
    private final BigDecimal precoUnitario;
    private BigDecimal quantidadeRecebida;

    ItemDaOrdem(UUID id, UUID insumoId, BigDecimal quantidade, BigDecimal precoUnitario,
            BigDecimal quantidadeRecebida) {
        this.id = id;
        this.insumoId = insumoId;
        this.quantidade = escala(quantidade);
        this.precoUnitario = precoUnitario;
        this.quantidadeRecebida = escala(quantidadeRecebida);
    }

    /** Reconstitui a partir da persistência. */
    public static ItemDaOrdem reconstituir(UUID id, UUID insumoId, BigDecimal quantidade,
            BigDecimal precoUnitario, BigDecimal quantidadeRecebida) {
        return new ItemDaOrdem(id, insumoId, quantidade, precoUnitario, quantidadeRecebida);
    }

    void alterarQuantidade(BigDecimal novaQuantidade) {
        this.quantidade = escala(novaQuantidade);
    }

    void registrarRecebimento(BigDecimal recebida) {
        this.quantidadeRecebida = escala(quantidadeRecebida.add(recebida));
    }

    public BigDecimal pendente() {
        return quantidade.subtract(quantidadeRecebida);
    }

    public boolean completo() {
        return pendente().signum() == 0;
    }

    /** Valor do item pelo preço gravado na ordem. */
    public BigDecimal valor() {
        return precoUnitario.multiply(quantidade).setScale(2, RoundingMode.HALF_UP);
    }

    public UUID id() { return id; }
    public UUID insumoId() { return insumoId; }
    public BigDecimal quantidade() { return quantidade; }
    public BigDecimal precoUnitario() { return precoUnitario; }
    public BigDecimal quantidadeRecebida() { return quantidadeRecebida; }

    private static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(ESCALA_DA_QUANTIDADE, RoundingMode.HALF_UP);
    }
}
