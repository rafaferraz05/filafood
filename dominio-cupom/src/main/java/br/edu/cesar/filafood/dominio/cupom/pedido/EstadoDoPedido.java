package br.edu.cesar.filafood.dominio.cupom.pedido;

/**
 * Estados do pedido na F10 (RN 5). O formulário individual chama de "recebido" o estado em que o
 * pedido nasce; aqui ele é {@code ENVIADO}, como no glossário. O rascunho é da F4 e não entra aqui.
 */
public enum EstadoDoPedido {

    ENVIADO("enviado"),
    EM_PREPARO("em preparo"),
    CONCLUIDO("concluído"),
    RECUSADO("recusado"),
    CANCELADO("cancelado");

    private final String rotulo;

    EstadoDoPedido(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Recusado e cancelado são finais: nada mais muda no pedido. */
    public boolean isFinal() {
        return this == RECUSADO || this == CANCELADO;
    }
}
