package br.edu.cesar.filafood.aplicacao.retirada;

import br.edu.cesar.filafood.dominio.retirada.EstadoDaRetirada;

/** A senha do pedido e em que ponto da retirada ele está, para o cliente ver em Meus pedidos (F14 RN 1). */
public record SenhaDoPedido(String senha, EstadoDaRetirada estado) {
}
