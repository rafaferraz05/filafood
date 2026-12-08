package br.edu.cesar.filafood.apresentacao.vendas;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

import br.edu.cesar.filafood.apresentacao.cupom.Formatos;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.vendas.Indicadores;
import br.edu.cesar.filafood.dominio.vendas.ItemDoRanking;
import br.edu.cesar.filafood.dominio.vendas.Modalidade;
import br.edu.cesar.filafood.dominio.vendas.Variacao;

/** Blocos de tela do painel e dos relatórios salvos (F13), para os dois mostrarem os números do mesmo jeito. */
final class Vitrine {

    private static final Locale BRASIL = Locale.of("pt", "BR");

    private Vitrine() {
    }

    static String modalidade(Modalidade modalidade) {
        return switch (modalidade) {
            case ENTREGA -> "Entrega";
            case RETIRADA -> "Retirada";
            case TODAS -> "Todas";
        };
    }

    static Modalidade modalidade(String rotulo) {
        for (Modalidade modalidade : Modalidade.values()) {
            if (modalidade(modalidade).equals(rotulo)) {
                return modalidade;
            }
        }
        return Modalidade.TODAS;
    }

    static String ticket(BigDecimal ticket) {
        return ticket == null ? "sem vendas" : Formatos.dinheiro(ticket);
    }

    static String variacao(Variacao variacao) {
        if (variacao.semBase()) {
            return "sem base de comparação";
        }
        String sinal = variacao.percentual().signum() > 0 ? "+" : "";
        return sinal + variacao.percentual().toPlainString().replace('.', ',') + "%";
    }

    static String percentual(BigDecimal valor) {
        return valor.toPlainString().replace('.', ',') + "%";
    }

    static String dia(DayOfWeek dia) {
        return dia.getDisplayName(TextStyle.FULL, BRASIL);
    }

    static Div indicadores(Indicadores indicadores) {
        return Formatos.kpis(
                Formatos.kpi("Pedidos", String.valueOf(indicadores.pedidos()), "concluídos no período"),
                Formatos.kpi("Receita líquida", Formatos.dinheiro(indicadores.receitaLiquida()),
                        "subtotal menos desconto, sem a taxa"),
                Formatos.kpi("Ticket médio", ticket(indicadores.ticketMedio()), "receita líquida por pedido"),
                Formatos.kpi("Itens vendidos", String.valueOf(indicadores.itens()), "soma das quantidades"),
                Formatos.kpi("Descontos", Formatos.dinheiro(indicadores.descontos()), "cupons aplicados"));
    }

    static Div ranking(List<ItemDoRanking> ranking) {
        Tabela tabela = new Tabela("#", "Produto", "Quantidade", "Receita bruta", "Participação");
        tabela.addClassName("tabela-rolavel");
        for (ItemDoRanking item : ranking) {
            tabela.linha(new Span(String.valueOf(item.posicao())), new Span(item.produto()),
                    new Span(String.valueOf(item.quantidade())), new Span(Formatos.dinheiro(item.receitaBruta())),
                    new Span(percentual(item.participacao())));
        }
        return new Div(Formatos.cartao("Ranking de produtos", tabela));
    }
}
