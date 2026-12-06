package br.edu.cesar.filafood.dominio.vendas;

/** Como o pedido chegou ao cliente. {@code TODAS} só existe como filtro do relatório. */
public enum Modalidade {
    ENTREGA, RETIRADA, TODAS;

    boolean aceita(Modalidade doPedido) {
        return this == TODAS || this == doPedido;
    }
}
