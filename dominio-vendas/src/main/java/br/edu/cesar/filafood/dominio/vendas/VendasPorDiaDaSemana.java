package br.edu.cesar.filafood.dominio.vendas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;

/**
 * F13 RN 5: média de cada dia da semana = receita líquida do dia ÷ quantas vezes ele ocorre no
 * período, contando os dias sem venda. A semana começa no domingo; em empate, o melhor dia é o que
 * vem primeiro. Sem receita no período, não há melhor dia.
 */
public record VendasPorDiaDaSemana(List<MediaDoDia> dias, DayOfWeek melhorDia) {

    public static final List<DayOfWeek> ORDEM = List.of(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    public static VendasPorDiaDaSemana de(List<PedidoContado> contados, Periodo periodo) {
        var dias = new ArrayList<MediaDoDia>();
        MediaDoDia melhor = null;
        for (var dia : ORDEM) {
            int ocorrencias = 0;
            for (var d = periodo.inicio(); !d.isAfter(periodo.fim()); d = d.plusDays(1)) {
                if (d.getDayOfWeek() == dia) {
                    ocorrencias++;
                }
            }
            var receita = contados.stream().filter(p -> p.conclusao().getDayOfWeek() == dia)
                    .map(PedidoContado::receitaLiquida).reduce(BigDecimal.ZERO, BigDecimal::add);
            var media = ocorrencias == 0 ? BigDecimal.ZERO.setScale(2)
                    : receita.divide(BigDecimal.valueOf(ocorrencias), 2, RoundingMode.HALF_UP);
            var linha = new MediaDoDia(dia, ocorrencias, receita.setScale(2), media);
            dias.add(linha);
            if (ocorrencias > 0 && media.signum() > 0 && (melhor == null || media.compareTo(melhor.media()) > 0)) {
                melhor = linha;
            }
        }
        return new VendasPorDiaDaSemana(List.copyOf(dias), melhor == null ? null : melhor.dia());
    }
}
