package br.edu.cesar.filafood.dominio.fidelidade;

import java.util.Objects;

public record EstadoPersistidoDaRecompensa(OfertaDaRecompensa oferta, Recompensa.Estado estado) {
    public EstadoPersistidoDaRecompensa { Objects.requireNonNull(oferta); Objects.requireNonNull(estado); }
}
