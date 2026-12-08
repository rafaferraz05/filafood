package br.edu.cesar.filafood.dominio.cupom.pedido;

/**
 * Consequências de um cancelamento aceito (RN 6): se o estoque volta (F1 RN 5) e se o uso do cupom é
 * liberado. As duas são feitas pela aplicação, na mesma transação do cancelamento.
 */
public record DesfechoDoCancelamento(boolean devolverEstoque, boolean liberarUsoDoCupom) {
}
