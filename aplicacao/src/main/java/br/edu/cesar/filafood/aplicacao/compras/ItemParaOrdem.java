package br.edu.cesar.filafood.aplicacao.compras;

import java.math.BigDecimal;

/** Insumo e quantidade pedidos em uma ordem de compra (F7 RN 5). */
public record ItemParaOrdem(String insumoId, BigDecimal quantidade) {
}
