package br.edu.cesar.filafood.dominio.retirada;

import java.util.UUID;

/** Identidade da retirada: substituta e imutável; a senha não serve de chave, pois se repete a cada dia. */
public record RetiradaId(UUID valor) {

    public RetiradaId {
        if (valor == null) {
            throw new IllegalArgumentException("o id da retirada é obrigatório");
        }
    }

    public static RetiradaId novo() {
        return new RetiradaId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return valor.toString();
    }
}
