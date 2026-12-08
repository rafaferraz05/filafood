package br.edu.cesar.filafood.dominio.preparo.estacao;

import java.util.UUID;

/** Identidade da estação de preparo. O nome é único na unidade, mas não é a identidade. */
public record EstacaoId(UUID valor) {

    public EstacaoId {
        if (valor == null) {
            throw new IllegalArgumentException("o id da estação é obrigatório");
        }
    }

    public static EstacaoId novo() {
        return new EstacaoId(UUID.randomUUID());
    }

    public static EstacaoId de(String valor) {
        return new EstacaoId(UUID.fromString(valor));
    }

    @Override
    public String toString() {
        return valor.toString();
    }
}
