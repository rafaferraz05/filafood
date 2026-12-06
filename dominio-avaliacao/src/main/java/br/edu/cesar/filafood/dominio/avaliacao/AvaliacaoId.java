package br.edu.cesar.filafood.dominio.avaliacao;

import java.util.UUID;

/** Identidade da avaliação: substituta, imutável e independente do pedido. */
public record AvaliacaoId(UUID valor) {

    public AvaliacaoId {
        if (valor == null) {
            throw new IllegalArgumentException("o id da avaliação é obrigatório");
        }
    }

    public static AvaliacaoId novo() {
        return new AvaliacaoId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return valor.toString();
    }
}
