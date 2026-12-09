package br.edu.cesar.filafood.dominio.compras;

import java.util.UUID;

/** Identidade da ordem de compra (F7 RN 5). */
public record OrdemDeCompraId(UUID valor) {

    public OrdemDeCompraId {
        if (valor == null) {
            throw new IllegalArgumentException("o id da ordem de compra é obrigatório");
        }
    }

    public static OrdemDeCompraId nova() {
        return new OrdemDeCompraId(UUID.randomUUID());
    }

    public static OrdemDeCompraId de(String texto) {
        return new OrdemDeCompraId(UUID.fromString(texto));
    }

    @Override
    public String toString() {
        return valor.toString();
    }
}
