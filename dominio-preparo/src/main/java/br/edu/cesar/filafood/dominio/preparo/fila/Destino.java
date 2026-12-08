package br.edu.cesar.filafood.dominio.preparo.fila;

/** Para onde o pedido concluído segue (RN 5): a fila de despacho da F2 ou a retirada na unidade. */
public enum Destino {

    ENTREGA("entrega"),
    RETIRADA("retirada");

    private final String rotulo;

    Destino(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
