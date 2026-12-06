package br.edu.cesar.filafood.dominio.avaliacao;

import java.util.Optional;

/** Porta de saída: consulta o pedido no contexto de atendimento. O adaptador vive na aplicação. */
public interface PedidoDaAvaliacao {

    Optional<PedidoAvaliavel> porId(String pedidoId);
}
