package br.edu.cesar.filafood.aplicacao.entrega.pedido;

/** Porta de leitura/atualização do pedido de referência enquanto a F4 não existe (ADR 0011). */
public interface PedidoDaEntregaRepositorioAplicacao {

    PedidoDaEntrega porId(String pedidoId);

    /** Pedidos do cliente só entram no despacho quando o ponto de entrega está disponível. */
    default boolean podeCriarEntregaAoConcluir(String pedidoId) {
        return true;
    }

    void marcarCancelado(String pedidoId);
}
