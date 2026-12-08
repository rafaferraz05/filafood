package br.edu.cesar.filafood.apresentacao.cupom;

import java.math.BigDecimal;
import java.util.List;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;

import br.edu.cesar.filafood.aplicacao.cupom.DetalheDoPedido;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.cupom.pedido.Modalidade;
import br.edu.cesar.filafood.dominio.cupom.pedido.TransicaoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.total.TotalDoPedido;

/**
 * Blocos do pedido com cupom, usados no novo pedido e nos detalhes do gestor e do cliente: os
 * indicadores de valores (F10 RN 4), os itens com o preço gravado (RN 2), o histórico de estados
 * (RN 5) e o prazo prometido pela cozinha (F11 RN 3).
 */
public final class ValoresDoPedido {

    private ValoresDoPedido() {
    }

    /**
     * Subtotal, desconto, valor do pedido, taxa estimada e total, como no protótipo do novo pedido. Sem
     * taxa aplicável (retirada ou endereço fora das zonas), a taxa aparece como travessão.
     */
    public static Div indicadores(TotalDoPedido total, String notaDoDesconto, boolean comTaxa, String notaDaTaxa) {
        String desconto = total.desconto().signum() == 0 ? Formatos.dinheiro(total.desconto())
                : "− " + Formatos.dinheiro(total.desconto());
        return Formatos.kpis(
                Formatos.kpi("Subtotal", Formatos.dinheiro(total.subtotal()), "preço vigente × quantidade"),
                Formatos.kpi("Desconto", desconto, notaDoDesconto),
                Formatos.kpi("Valor do pedido", Formatos.dinheiro(total.valorDoPedido()), "subtotal − desconto"),
                Formatos.kpi("Taxa estimada", comTaxa ? Formatos.dinheiro(total.taxa()) : "—", notaDaTaxa),
                Formatos.kpi("Total", Formatos.dinheiro(total.total()), comTaxa ? "valor do pedido + taxa"
                        : "valor do pedido"));
    }

    /** Cartão dos valores gravados no envio; o total final aparece quando o despacho já gravou a taxa. */
    public static Section valores(DetalheDoPedido detalhe) {
        boolean retirada = Modalidade.RETIRADA.rotulo().equals(detalhe.modalidade());
        boolean comTaxa = !retirada && detalhe.entregaLocalizada();
        Div conteudo = new Div();
        detalhe.valores().ifPresentOrElse(
                total -> conteudo.add(indicadores(total, detalhe.cupom().orElse("sem cupom"), comTaxa,
                        retirada ? "retirada não tem taxa" : comTaxa ? "estimada no envio" : "calculada no despacho")),
                () -> conteudo.add(nota("Pedido anterior ao cálculo do total: sem valores detalhados.")));
        detalhe.totalFinal().ifPresent(finalComTaxa -> conteudo.add(nota("Total final "
                + Formatos.dinheiro(finalComTaxa.total()) + ", com a taxa de " + Formatos.dinheiro(finalComTaxa.taxa())
                + " gravada no despacho.")));
        return Formatos.cartaoComNota("Valores do pedido", "gravados no envio", conteudo);
    }

    public static Section itens(DetalheDoPedido detalhe) {
        Tabela tabela = new Tabela("Produto", "Qtd.", "Preço gravado", "Valor");
        for (DetalheDoPedido.Item item : detalhe.itens()) {
            Span nome = new Span(item.nome());
            nome.addClassName("destaque");
            tabela.linha(nome, new Span(String.valueOf(item.quantidade())),
                    new Span(item.precoUnitario().map(Formatos::dinheiro).orElse("—")),
                    new Span(item.precoUnitario()
                            .map(preco -> Formatos.dinheiro(preco.multiply(BigDecimal.valueOf(item.quantidade()))))
                            .orElse("—")));
        }
        return Formatos.cartaoComNota("Itens", "preços do momento do envio", tabela);
    }

    public static Section cupom(DetalheDoPedido detalhe) {
        Paragraph texto = nota(detalhe.cupom()
                .map(codigo -> "Cupom " + codigo + " aplicado. O uso fica ligado a este pedido e conta nos limites "
                        + "até um cancelamento ou recusa liberá-lo.")
                .orElse("Pedido sem cupom."));
        return Formatos.cartaoComNota("Cupom", "F10 RN 3 e RN 6", texto);
    }

    /** Histórico de estados como a linha do tempo do protótipo: cada transição com data, hora e motivo. */
    public static Section historico(DetalheDoPedido detalhe) {
        UnorderedList linha = new UnorderedList();
        linha.addClassName("linha-tempo");
        List<TransicaoDoPedido> transicoes = detalhe.historico();
        for (int i = 0; i < transicoes.size(); i++) {
            TransicaoDoPedido transicao = transicoes.get(i);
            // Estado e hora num só texto: o badge do estado continua sendo o único "enviado" da tela.
            Span titulo = new Span(transicao.estado().rotulo() + " · " + Formatos.diaEHora(transicao.em()));
            titulo.addClassName("lt-titulo");
            ListItem item = new ListItem(titulo);
            item.addClassName(i == transicoes.size() - 1 ? "atual" : "feito");
            if (!transicao.motivo().isBlank()) {
                Div motivo = new Div(transicao.motivo());
                motivo.addClassName("lt-nota");
                item.add(motivo);
            }
            linha.add(item);
        }
        detalhe.prazoPrometido().ifPresent(prazo -> {
            Div nota = new Div("Prazo prometido pela cozinha: " + Formatos.hora(prazo) + ".");
            nota.addClassName("lt-nota");
            linha.add(new ListItem(nota));
        });
        return Formatos.cartaoComNota("Histórico de estados", "toda transição grava data e hora", linha);
    }

    /** Subtítulo do detalhe: cliente, modalidade com endereço e o prazo prometido. */
    public static String resumo(DetalheDoPedido detalhe) {
        StringBuilder texto = new StringBuilder(detalhe.cliente() == null || detalhe.cliente().isBlank() ? "Cliente"
                : detalhe.cliente());
        texto.append(" · ").append(detalhe.modalidade());
        if (detalhe.endereco() != null && !detalhe.endereco().isBlank()) {
            texto.append(" em ").append(detalhe.endereco());
        }
        detalhe.prazoPrometido().ifPresent(prazo -> texto.append(" · prazo prometido ").append(Formatos.hora(prazo)));
        return texto.toString();
    }

    private static Paragraph nota(String texto) {
        Paragraph paragrafo = new Paragraph(texto);
        paragrafo.addClassName("vazio-nota");
        return paragrafo;
    }
}
