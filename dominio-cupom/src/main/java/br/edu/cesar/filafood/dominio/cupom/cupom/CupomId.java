package br.edu.cesar.filafood.dominio.cupom.cupom;

import java.util.UUID;

/** Identidade do cupom. O código é único na rede, mas não é a identidade: pode ser corrigido. */
public record CupomId(UUID valor) {

    public CupomId {
        if (valor == null) {
            throw new IllegalArgumentException("o id do cupom é obrigatório");
        }
    }

    public static CupomId novo() {
        return new CupomId(UUID.randomUUID());
    }

    public static CupomId de(String valor) {
        return new CupomId(UUID.fromString(valor));
    }

    @Override
    public String toString() {
        return valor.toString();
    }
}
