package br.edu.cesar.filafood.dominio.compras;

import java.time.Instant;
import java.util.UUID;

/** Toda transição de estado da ordem grava data e hora (F7 RN 5). */
public record TransicaoDaOrdem(UUID id, EstadoDaOrdem estado, Instant em) {
}
