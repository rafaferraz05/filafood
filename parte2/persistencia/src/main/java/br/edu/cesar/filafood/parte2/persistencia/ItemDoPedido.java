package br.edu.cesar.filafood.parte2.persistencia;

/** Um item do pedido: quanto de um insumo ele consome do estoque. */
public record ItemDoPedido(String insumo, int quantidade) {

    public ItemDoPedido {
        if (insumo == null || insumo.isBlank()) {
            throw new IllegalArgumentException("O insumo é obrigatório.");
        }
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
    }
}
