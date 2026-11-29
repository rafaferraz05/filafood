package br.edu.cesar.filafood.parte2.central;

import java.io.IOException;

/**
 * Entrega o pedido aceito à fila da região. Só deve retornar quando o broker confirmou que
 * guardou a mensagem; qualquer exceção faz a central desfazer a gravação do pedido.
 */
public interface PublicadorDePedidos {

    void publicar(String fila, PedidoRecebido pedido) throws IOException;

    /** Para o GET /saude: {@code false} quando a conexão com o broker caiu. */
    default boolean disponivel() {
        return true;
    }
}
