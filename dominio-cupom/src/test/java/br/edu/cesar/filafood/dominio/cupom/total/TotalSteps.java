package br.edu.cesar.filafood.dominio.cupom.total;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.pedido.Modalidade;
import br.edu.cesar.filafood.dominio.cupom.suporte.MundoDoCupom;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos do cálculo do desconto e do total (F10 RN 4). */
public class TotalSteps {

    private final MundoDoCupom mundo;
    private TotalDoPedido totalFinal;

    public TotalSteps(MundoDoCupom mundo) {
        this.mundo = mundo;
    }

    /** A regra da zona é da F2; aqui basta o efeito: taxa fixa, zerada acima do mínimo. */
    @Dado("a zona do endereço cobra {double} de taxa e isenta pedidos acima de {double}")
    public void zonaDoEndereco(double taxa, double minimo) {
        BigDecimal valorDaTaxa = MundoDoCupom.dinheiro(taxa);
        BigDecimal valorMinimo = MundoDoCupom.dinheiro(minimo);
        mundo.taxa = valor -> valor.compareTo(valorMinimo) > 0 ? BigDecimal.ZERO : valorDaTaxa;
    }

    @Quando("o sistema calcula o total de um pedido de {word} com subtotal {double} sem cupom")
    public void calcularSemCupom(String modalidade, double subtotal) {
        mundo.total = CalculoDoTotal.calcular(MundoDoCupom.dinheiro(subtotal), Optional.empty(),
                modalidade(modalidade), mundo.taxa);
    }

    @Quando("o sistema calcula o total de um pedido de {word} com subtotal {double} e o cupom {string}")
    public void calcularComCupom(String modalidade, double subtotal, String codigo) {
        mundo.total = CalculoDoTotal.calcular(MundoDoCupom.dinheiro(subtotal), Optional.of(mundo.cupom(codigo)),
                modalidade(modalidade), mundo.taxa);
    }

    @Dado("o sistema calculou o total de um pedido de {word} com subtotal {double} e o cupom {string}")
    public void calculou(String modalidade, double subtotal, String codigo) {
        calcularComCupom(modalidade, subtotal, codigo);
    }

    @Quando("a entrega grava a taxa {double} no despacho")
    public void taxaDoDespacho(double taxa) {
        totalFinal = mundo.total.comTaxaDoDespacho(MundoDoCupom.dinheiro(taxa));
    }

    @Então("os valores do pedido são subtotal {double}, desconto {double}, valor do pedido {double}, taxa {double} e total {double}")
    public void valores(double subtotal, double desconto, double valorDoPedido, double taxa, double total) {
        igual(subtotal, mundo.total.subtotal(), "subtotal");
        igual(desconto, mundo.total.desconto(), "desconto");
        igual(valorDoPedido, mundo.total.valorDoPedido(), "valor do pedido");
        igual(taxa, mundo.total.taxa(), "taxa");
        igual(total, mundo.total.total(), "total");
    }

    @Então("o desconto é {double}")
    public void desconto(double desconto) {
        igual(desconto, mundo.total.desconto(), "desconto");
    }

    @Então("o total final é {double}")
    public void totalFinal(double total) {
        igual(total, totalFinal.total(), "total final");
    }

    @Então("o valor do pedido continua {double}")
    public void valorDoPedidoContinua(double valor) {
        igual(valor, totalFinal.valorDoPedido(), "valor do pedido");
    }

    private static Modalidade modalidade(String texto) {
        return switch (texto) {
            case "entrega" -> Modalidade.ENTREGA;
            case "retirada" -> Modalidade.RETIRADA;
            default -> throw new IllegalArgumentException("modalidade desconhecida no cenário: " + texto);
        };
    }

    private static void igual(double esperado, BigDecimal obtido, String campo) {
        assertEquals(0, MundoDoCupom.dinheiro(esperado).compareTo(obtido),
                campo + ": esperado " + esperado + ", obtido " + obtido);
    }
}
