package br.edu.cesar.filafood.dominio.recorrencia;

import java.time.*;
import java.util.Set;

/** Geração e janela de refeição são horários distintos, no fuso explícito do plano. */
public record AgendaSemanal(Set<DayOfWeek> dias, LocalDate inicio, LocalTime geracao,
        LocalTime janelaInicio, LocalTime janelaFim, ZoneId fuso) {
    public AgendaSemanal {
        Validacao.exigir(dias != null && !dias.isEmpty(), "selecione ao menos um dia da semana");
        Validacao.exigir(dias.stream().allMatch(d -> d != null), "dia da semana inválido");
        dias = Set.copyOf(dias);
        Validacao.exigir(inicio != null && geracao != null && janelaInicio != null
                && janelaFim != null && fuso != null, "informe datas, horários e fuso da agenda");
        Validacao.exigir(geracao.isBefore(janelaInicio) && janelaInicio.isBefore(janelaFim),
                "a geração deve anteceder a janela da refeição no mesmo dia");
    }
    public boolean contem(LocalDate data) {
        return data != null && !data.isBefore(inicio) && dias.contains(data.getDayOfWeek());
    }
    public Instant momentoDaGeracao(LocalDate data) {
        Validacao.exigir(contem(data), "a data não pertence à agenda do plano");
        return data.atTime(geracao).atZone(fuso).toInstant();
    }
}
