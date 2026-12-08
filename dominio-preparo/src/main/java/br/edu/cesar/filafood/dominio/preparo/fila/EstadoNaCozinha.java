package br.edu.cesar.filafood.dominio.preparo.fila;

/**
 * Estado do pedido como a cozinha o acompanha. O nome dos estados é o do glossário; o pedido nasce
 * enviado e é a cozinha que o leva a em preparo e a concluído.
 */
public enum EstadoNaCozinha {

    ENVIADO("enviado"),
    EM_PREPARO("em preparo"),
    CONCLUIDO("concluído"),
    RECUSADO("recusado"),
    CANCELADO("cancelado");

    private final String rotulo;

    EstadoNaCozinha(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Enviado ou em preparo: o pedido ainda ocupa a cozinha e pode atrasar. */
    public boolean isAberto() {
        return this == ENVIADO || this == EM_PREPARO;
    }
}
