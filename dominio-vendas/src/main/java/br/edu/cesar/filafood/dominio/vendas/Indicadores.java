package br.edu.cesar.filafood.dominio.vendas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * F13 RN 2: pedidos contados, receita líquida, ticket médio, itens e descontos.
 * Sem pedidos, o ticket médio é {@code null} ("sem vendas"), e não zero.
 */
public record Indicadores(int pedidos, BigDecimal receitaLiquida, BigDecimal ticketMedio, int itens,
        BigDecimal descontos, BigDecimal receitaBruta) {

    public static Indicadores de(List<PedidoContado> contados) {
        var liquida = BigDecimal.ZERO;
        var descontos = BigDecimal.ZERO;
        var bruta = BigDecimal.ZERO;
        int itens = 0;
        for (var p : contados) {
            liquida = liquida.add(p.receitaLiquida());
            descontos = descontos.add(p.desconto());
            bruta = bruta.add(p.subtotal());
            itens += p.quantidadeDeItens();
        }
        BigDecimal ticket = contados.isEmpty() ? null
                : liquida.divide(BigDecimal.valueOf(contados.size()), 2, RoundingMode.HALF_UP);
        return new Indicadores(contados.size(), liquida.setScale(2, RoundingMode.HALF_UP), ticket,
                itens, descontos.setScale(2, RoundingMode.HALF_UP), bruta.setScale(2, RoundingMode.HALF_UP));
    }

    public boolean semVendas() {
        return pedidos == 0;
    }
}
