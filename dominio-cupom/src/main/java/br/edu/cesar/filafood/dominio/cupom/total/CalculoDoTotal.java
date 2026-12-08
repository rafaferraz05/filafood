package br.edu.cesar.filafood.dominio.cupom.total;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.TipoDeCupom;
import br.edu.cesar.filafood.dominio.cupom.pedido.Modalidade;

/**
 * Cálculo do desconto e do total (RN 4).
 *
 * <p>O desconto percentual é o subtotal vezes o percentual dividido por 100; o de valor fixo é o
 * próprio valor do cupom. Nos dois tipos, o desconto é limitado ao desconto máximo, quando houver,
 * nunca passa do subtotal e é arredondado ao centavo, com metade para cima. O valor do pedido é o
 * subtotal menos o desconto. Na retirada, o total é o valor do pedido; na entrega, soma a taxa
 * estimada pela zona sobre o valor do pedido já com desconto, e por isso um cupom pode fazer o
 * pedido perder a isenção da taxa.
 */
public final class CalculoDoTotal {

    private static final BigDecimal CEM = new BigDecimal("100");

    private CalculoDoTotal() {
    }

    public static BigDecimal desconto(Cupom cupom, BigDecimal subtotal) {
        BigDecimal bruto = cupom.tipo() == TipoDeCupom.PERCENTUAL
                ? subtotal.multiply(cupom.valor()).divide(CEM, 10, RoundingMode.HALF_UP)
                : cupom.valor();
        BigDecimal limitado = cupom.descontoMaximo().map(bruto::min).orElse(bruto).min(subtotal);
        return limitado.setScale(2, RoundingMode.HALF_UP);
    }

    public static TotalDoPedido calcular(BigDecimal subtotal, Optional<Cupom> cupom, Modalidade modalidade,
            TaxaEstimada taxa) {
        BigDecimal desconto = cupom.map(aplicado -> desconto(aplicado, subtotal)).orElse(BigDecimal.ZERO);
        BigDecimal valorDoPedido = subtotal.subtract(desconto);
        BigDecimal taxaEstimada = modalidade == Modalidade.ENTREGA
                ? taxa.paraValorDoPedido(valorDoPedido.setScale(2, RoundingMode.HALF_UP))
                : BigDecimal.ZERO;
        return new TotalDoPedido(subtotal, desconto, valorDoPedido, taxaEstimada, valorDoPedido.add(taxaEstimada));
    }
}
