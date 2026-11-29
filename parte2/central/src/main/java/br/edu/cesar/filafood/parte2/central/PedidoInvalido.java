package br.edu.cesar.filafood.parte2.central;

/** O corpo do POST /pedidos não forma um pedido válido. Vira HTTP 400 com a mensagem. */
public final class PedidoInvalido extends Exception {

    public PedidoInvalido(String mensagem) {
        super(mensagem);
    }
}
