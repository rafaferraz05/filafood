package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.fidelidade;

import jakarta.persistence.*;
import java.time.Instant;

@Embeddable
public class MovimentacaoValorJpa {
    @Column(nullable = false, length = 30) String tipo;
    @Column(nullable = false, length = 100) String origem;
    @Column(nullable = false) long pontos;
    @Column(name = "data_hora", nullable = false) Instant dataHora;
    protected MovimentacaoValorJpa() {}
}
