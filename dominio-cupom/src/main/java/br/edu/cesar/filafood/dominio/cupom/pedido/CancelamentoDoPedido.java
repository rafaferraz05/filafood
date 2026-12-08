package br.edu.cesar.filafood.dominio.cupom.pedido;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;

/**
 * Cancelamento do pedido e liberação do uso do cupom (RN 6).
 *
 * <p>Cancelar exige motivo. O cliente cancela apenas pedido enviado. O pedido em preparo só é
 * cancelado pelo gestor, e devolve o estoque (F1 RN 5). Pedido cancelado antes de concluído libera o
 * uso do cupom; cancelado depois de concluído, pelo desfecho da entrega, mantém o uso consumido,
 * porque o pedido já foi produzido.
 */
public final class CancelamentoDoPedido {

    private CancelamentoDoPedido() {
    }

    public static DesfechoDoCancelamento avaliar(EstadoDoPedido atual, Origem quem, String motivo) {
        if (atual.isFinal()) {
            throw new RegraDeNegocioException("pedido recusado ou cancelado não pode ser alterado");
        }
        if (atual == EstadoDoPedido.CONCLUIDO && quem != Origem.ENTREGA) {
            throw new RegraDeNegocioException("pedido concluído só é cancelado pelo desfecho da entrega");
        }
        if (quem == Origem.CLIENTE && atual != EstadoDoPedido.ENVIADO) {
            throw new RegraDeNegocioException("o cliente só pode cancelar pedido enviado antes do preparo");
        }
        if (atual == EstadoDoPedido.EM_PREPARO && quem != Origem.GESTOR) {
            throw new RegraDeNegocioException("o pedido em preparo só é cancelado pelo gestor da unidade");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new RegraDeNegocioException("informe o motivo do cancelamento");
        }
        boolean antesDeConcluir = atual != EstadoDoPedido.CONCLUIDO;
        return new DesfechoDoCancelamento(atual == EstadoDoPedido.EM_PREPARO, antesDeConcluir);
    }
}
