package br.edu.cesar.filafood.dominio.cupom.pedido;

import java.math.BigDecimal;
import java.math.RoundingMode;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;

/**
 * Item do pedido com o preço unitário gravado na criação (RN 2). O preço não muda depois, mesmo que o
 * cardápio mude: o pedido registra o que o cliente pagou.
 */
public record ItemComPreco(String produtoId, String nome, int quantidade, BigDecimal precoUnitario) {

    public ItemComPreco {
        if (produtoId == null || produtoId.isBlank()) {
            throw new RegraDeNegocioException("informe o produto");
        }
        if (quantidade <= 0) {
            throw new RegraDeNegocioException("a quantidade deve ser maior que zero");
        }
        if (precoUnitario == null || precoUnitario.signum() < 0) {
            throw new RegraDeNegocioException("o produto não tem preço vigente na unidade");
        }
        nome = nome == null ? "" : nome;
        precoUnitario = precoUnitario.setScale(2, RoundingMode.HALF_UP);
    }

    /** Preço unitário gravado vezes a quantidade. */
    public BigDecimal valor() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade)).setScale(2, RoundingMode.HALF_UP);
    }
}
