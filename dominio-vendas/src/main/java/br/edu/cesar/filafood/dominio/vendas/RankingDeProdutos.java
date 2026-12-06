package br.edu.cesar.filafood.dominio.vendas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * F13 RN 4: produtos ordenados pela receita bruta (maior primeiro); em empate, a maior quantidade e
 * depois o nome. A participação usa a receita bruta de todos os produtos, não só dos N exibidos.
 */
public final class RankingDeProdutos {

    private RankingDeProdutos() {
    }

    private record Acumulo(String produtoId, String produto, int quantidade, BigDecimal receita) {
    }

    public static List<ItemDoRanking> de(List<PedidoContado> contados, int quantidade) {
        var porProduto = new LinkedHashMap<String, Acumulo>();
        for (var pedido : contados) {
            for (var item : pedido.itens()) {
                porProduto.merge(item.produtoId(),
                        new Acumulo(item.produtoId(), item.produto(), item.quantidade(), item.receitaBruta()),
                        (a, b) -> new Acumulo(a.produtoId(), a.produto(), a.quantidade() + b.quantidade(),
                                a.receita().add(b.receita())));
            }
        }
        var total = porProduto.values().stream().map(Acumulo::receita).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() == 0) {
            return List.of();
        }
        var ordenados = new ArrayList<>(porProduto.values());
        ordenados.sort(Comparator.comparing(Acumulo::receita).reversed()
                .thenComparing(Comparator.comparingInt(Acumulo::quantidade).reversed())
                .thenComparing(Acumulo::produto));
        var ranking = new ArrayList<ItemDoRanking>();
        for (int i = 0; i < ordenados.size() && i < quantidade; i++) {
            var a = ordenados.get(i);
            var participacao = a.receita().multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP);
            ranking.add(new ItemDoRanking(i + 1, a.produtoId(), a.produto(), a.quantidade(),
                    a.receita().setScale(2, java.math.RoundingMode.HALF_UP), participacao));
        }
        return List.copyOf(ranking);
    }
}
