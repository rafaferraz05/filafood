package br.edu.cesar.filafood.dominio.cupom.cupom;

/** Tipo do desconto do cupom (RN 1 e RN 4). */
public enum TipoDeCupom {

    PERCENTUAL("percentual"),
    VALOR_FIXO("valor fixo");

    private final String rotulo;

    TipoDeCupom(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
