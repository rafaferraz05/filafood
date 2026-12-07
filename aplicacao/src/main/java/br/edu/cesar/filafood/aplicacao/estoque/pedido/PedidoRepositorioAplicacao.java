package br.edu.cesar.filafood.aplicacao.estoque.pedido;

import java.util.List;

/**
 * Porta do pedido que a F1 precisa: itens, unidade e estado (RN 4 e RN 5).
 *
 * O pedido é do contexto de atendimento (F4). A baixa e a devolução dependem desta porta.
 */
public interface PedidoRepositorioAplicacao {

    PedidoParaPreparo porId(String pedidoId);

    /** Lê o pedido sob bloqueio de escrita até o fim da operação de preparo. */
    PedidoParaPreparo porIdParaAlterar(String pedidoId);

    /** Pedidos da unidade que têm itens (pedidos de entrega sem itens não entram no preparo). */
    List<PedidoParaPreparo> daUnidade(String unidadeId);

    void marcarEmPreparo(String pedidoId);

    void marcarConcluido(String pedidoId);

    void marcarCancelado(String pedidoId);

    /** Registra a recusa no histórico do cliente e preserva o fluxo dos pedidos de referência. */
    boolean recusarSeDoCliente(String pedidoId, String motivo);
}
