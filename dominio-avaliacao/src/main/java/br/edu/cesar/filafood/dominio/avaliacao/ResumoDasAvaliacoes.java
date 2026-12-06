package br.edu.cesar.filafood.dominio.avaliacao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * F12 RN 6: avaliações de uma unidade ou produto, da mais recente para a mais antiga, com a nota
 * média (uma casa decimal, metade para cima). Sem avaliações, a média é {@code null} (sem nota).
 */
public record ResumoDasAvaliacoes(int total, int comComentario, BigDecimal media,
        Map<Integer, Integer> distribuicao, List<AvaliacaoPublica> avaliacoes) {

    public static ResumoDasAvaliacoes de(List<Avaliacao> lista) {
        var ordenadas = lista.stream()
                .sorted(Comparator.comparing(Avaliacao::getRegistradaEm).reversed())
                .toList();
        var distribuicao = new TreeMap<Integer, Integer>(Comparator.reverseOrder());
        for (int n = 5; n >= 1; n--) {
            distribuicao.put(n, 0);
        }
        int soma = 0;
        int comComentario = 0;
        for (var a : ordenadas) {
            soma += a.getNota().valor();
            distribuicao.merge(a.getNota().valor(), 1, Integer::sum);
            if (a.getComentario() != null) {
                comComentario++;
            }
        }
        BigDecimal media = ordenadas.isEmpty() ? null
                : BigDecimal.valueOf(soma).divide(BigDecimal.valueOf(ordenadas.size()), 1, RoundingMode.HALF_UP);
        return new ResumoDasAvaliacoes(ordenadas.size(), comComentario, media, distribuicao,
                ordenadas.stream().map(AvaliacaoPublica::de).toList());
    }
}
