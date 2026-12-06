package br.edu.cesar.filafood.dominio.vendas;

import java.math.BigDecimal;
import java.time.DayOfWeek;

/** Um dia da semana no período: ocorrências, receita líquida e a média por ocorrência. */
public record MediaDoDia(DayOfWeek dia, int ocorrencias, BigDecimal receitaLiquida, BigDecimal media) {
}
