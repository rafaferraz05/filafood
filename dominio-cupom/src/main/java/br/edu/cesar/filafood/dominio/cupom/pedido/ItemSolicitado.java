package br.edu.cesar.filafood.dominio.cupom.pedido;

/** Linha que o cliente pede, antes de a montagem gravar o preço do momento (RN 2). */
public record ItemSolicitado(String produtoId, int quantidade) {
}
