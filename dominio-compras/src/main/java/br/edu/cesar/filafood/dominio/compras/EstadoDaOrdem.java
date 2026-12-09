package br.edu.cesar.filafood.dominio.compras;

/** Estados da ordem de compra (F7 RN 5). Aberta = enviada ou recebida parcialmente. */
public enum EstadoDaOrdem {

    RASCUNHO("rascunho"),
    ENVIADA("enviada"),
    RECEBIDA_PARCIALMENTE("recebida parcialmente"),
    RECEBIDA("recebida"),
    CANCELADA("cancelada");

    private final String rotulo;

    EstadoDaOrdem(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Conta na quantidade em ordens abertas (RN 3) e trava a desativação do fornecedor (RN 1). */
    public boolean aberta() {
        return this == ENVIADA || this == RECEBIDA_PARCIALMENTE;
    }

    public static EstadoDaOrdem porRotulo(String rotulo) {
        for (EstadoDaOrdem estado : values()) {
            if (estado.rotulo.equals(rotulo)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("estado da ordem desconhecido: " + rotulo);
    }
}
