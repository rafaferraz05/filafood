package br.edu.cesar.filafood.dominio.avaliacao;

import java.util.List;

/**
 * Fatos do pedido que a avaliação precisa, trazidos pela porta {@link PedidoDaAvaliacao}.
 * O domínio de avaliação não conhece o domínio de atendimento (padrões, regra 2).
 */
public record PedidoAvaliavel(String id, String clienteId, String unidadeId, boolean concluido,
        List<String> produtos) {

    public PedidoAvaliavel {
        produtos = List.copyOf(produtos);
    }
}
