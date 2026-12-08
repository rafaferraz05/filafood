package br.edu.cesar.filafood.dominio.cupom.cupom;

/**
 * Situação do cupom na lista de cupons. O cadastro só guarda ativo ou desativado; o cupom ativo cuja
 * validade já terminou aparece como expirado (glossário, "Estado do cupom").
 */
public enum SituacaoDoCupom {

    ATIVO("ativo"),
    EXPIRADO("expirado"),
    DESATIVADO("desativado");

    private final String rotulo;

    SituacaoDoCupom(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
