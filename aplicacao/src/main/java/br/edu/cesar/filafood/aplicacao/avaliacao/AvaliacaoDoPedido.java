package br.edu.cesar.filafood.aplicacao.avaliacao;

import java.time.Instant;

/** Avaliação já registrada de um pedido, para o cliente ver na tela do pedido (F12 RN 1). */
public record AvaliacaoDoPedido(int nota, String comentario, Instant registradaEm) {
}
