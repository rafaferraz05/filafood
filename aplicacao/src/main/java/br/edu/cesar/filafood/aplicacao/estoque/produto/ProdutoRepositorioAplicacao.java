package br.edu.cesar.filafood.aplicacao.estoque.produto;

import java.util.List;

/**
 * Porta de leitura do cardápio (F6). Implementada por `CardapioParaOEstoque`, que lê os produtos
 * pela porta `ProdutosDoCardapio`; o id é o mesmo do item do pedido.
 */
public interface ProdutoRepositorioAplicacao {

    List<ProdutoResumo> daUnidade(String unidadeId);
}
