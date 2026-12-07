package br.edu.cesar.filafood.aplicacao.atendimento.pedido;

import java.util.List;

public record CatalogoParaPedido(String unidadeId, String nomeDaUnidade, List<ProdutoParaPedido> produtos) {
}
