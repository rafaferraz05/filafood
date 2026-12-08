package br.edu.cesar.filafood.aplicacao.retirada;

/** Linha da lista de chamada: o que o atendente vê de um pedido pronto aguardando retirada (F14 RN 2 e RN 4). */
public record ItemDaChamada(String pedidoId, String senha, String cliente, long minutosAguardando,
        boolean naoRetirado) {
}
