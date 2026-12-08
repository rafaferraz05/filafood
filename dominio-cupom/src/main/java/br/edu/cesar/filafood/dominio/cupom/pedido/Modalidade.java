package br.edu.cesar.filafood.dominio.cupom.pedido;

/** Como o cliente recebe o pedido (RN 2): na entrega há taxa da zona; na retirada, não. */
public enum Modalidade {

    ENTREGA("entrega"),
    RETIRADA("retirada na unidade");

    private final String rotulo;

    Modalidade(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
