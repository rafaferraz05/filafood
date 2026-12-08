package br.edu.cesar.filafood.dominio.cupom.pedido;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Pedido montado e aceito pela RN 2: unidade, cliente, modalidade e itens com o preço do momento.
 * O subtotal é a soma do preço unitário gravado vezes a quantidade de cada item.
 */
public record PedidoMontado(String unidadeId, String clienteId, Modalidade modalidade, List<ItemComPreco> itens) {

    public PedidoMontado {
        itens = List.copyOf(itens);
    }

    public BigDecimal subtotal() {
        return itens.stream().map(ItemComPreco::valor).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
