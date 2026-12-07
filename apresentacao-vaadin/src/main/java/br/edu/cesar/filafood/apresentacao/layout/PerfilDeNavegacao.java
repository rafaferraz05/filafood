package br.edu.cesar.filafood.apresentacao.layout;

import java.util.Locale;

public enum PerfilDeNavegacao {
    CLIENTE("Cliente"),
    GESTOR("Gestor da unidade"),
    COZINHA("Atendente ou cozinheiro"),
    ENTREGADOR("Entregador"),
    ADMINISTRADOR("Administrador da rede");

    private final String titulo;

    PerfilDeNavegacao(String titulo) {
        this.titulo = titulo;
    }

    public String titulo() {
        return titulo;
    }

    String chave() {
        return name().toLowerCase(Locale.ROOT);
    }
}
