package br.edu.cesar.filafood.dominio.vendas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Pedido no estado concluído, pela data de conclusão (F13 RN 2). O que foi cancelado depois de
 * concluído não chega aqui: o adaptador da porta {@link PedidosContados} já o filtra.
 */
public record PedidoContado(String id, LocalDate conclusao, Modalidade modalidade, BigDecimal desconto,
        List<ItemVendido> itens) {

    public PedidoContado {
        itens = List.copyOf(itens);
    }

    public BigDecimal subtotal() {
        return itens.stream().map(ItemVendido::receitaBruta).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Receita líquida: subtotal menos desconto, sem a taxa de entrega. */
    public BigDecimal receitaLiquida() {
        return subtotal().subtract(desconto).setScale(2, RoundingMode.HALF_UP);
    }

    public int quantidadeDeItens() {
        return itens.stream().mapToInt(ItemVendido::quantidade).sum();
    }
}
