package br.edu.cesar.filafood.dominio.preparo.prazo;

/** Item do pedido que chega à cozinha, antes de ganhar estação e tempo pela configuração (RN 3). */
public record ItemRecebido(String produtoId, String nome, int quantidade) {
}
