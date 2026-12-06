package br.edu.cesar.filafood.dominio.vendas;

import java.util.UUID;

/** Identidade do relatório salvo: substituta e imutável. */
public record RelatorioId(UUID valor) {

    public RelatorioId {
        if (valor == null) {
            throw new IllegalArgumentException("o id do relatório é obrigatório");
        }
    }

    public static RelatorioId novo() {
        return new RelatorioId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return valor.toString();
    }
}
