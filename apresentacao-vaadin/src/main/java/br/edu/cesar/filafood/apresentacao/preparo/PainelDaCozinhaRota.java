package br.edu.cesar.filafood.apresentacao.preparo;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.preparo.PainelDaCozinha;
import br.edu.cesar.filafood.aplicacao.preparo.PainelDoGestorServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.cupom.Formatos;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Identificadores;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;

/** Tela Painel do gestor (F11 RN 6): atrasos, alertas gravados, carga das estações e conclusão real. */
@Route(value = "painel-da-cozinha", layout = MainLayout.class)
@PageTitle("FilaFood · Painel da cozinha")
public class PainelDaCozinhaRota extends Div {

    private static final DateTimeFormatter DIA_COMPLETO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")
            .withZone(Formatos.FUSO);

    private final PainelDoGestorServicoAplicacao servico;
    private final Div conteudo = new Div();

    public PainelDaCozinhaRota(PainelDoGestorServicoAplicacao servico) {
        this.servico = servico;
        add(conteudo, Formatos.rodape("Atrasado: passou do prazo prometido. Acima de 15 minutos, um alerta é gravado, "
                + "uma vez por pedido, com a estação de maior carga."));
        render();
    }

    private void render() {
        PainelDaCozinha painel = servico.consultar(UnidadeDeDemonstracao.ID);
        conteudo.removeAll();
        Div barra = new Div(Acao.claro("Atualizar painel", this::render));
        barra.addClassName("barra");
        conteudo.add(new Cabecalho("Painel da cozinha", "Atrasos, alertas e carga da cozinha da unidade "
                + UnidadeDeDemonstracao.NOME + " em " + DIA_COMPLETO.format(painel.consultadoEm()) + "."), barra);
        Div indicadores = Formatos.kpis(
                Formatos.kpi("Atrasados", String.valueOf(painel.atrasados().size()),
                        painel.atrasados().isEmpty() ? "todos no prazo"
                                : numeros(painel.atrasados().stream().map(PainelDaCozinha.PedidoAtrasado::pedidoId).toList())),
                Formatos.kpi("Alertas", String.valueOf(painel.alertas().size()), "acima de 15 min"),
                Formatos.kpi("Na fila", String.valueOf(painel.naFila()), "enviados"),
                Formatos.kpi("Em preparo", String.valueOf(painel.emPreparo()), "com a baixa aceita"),
                Formatos.kpi("Concluídos hoje", String.valueOf(painel.concluidosHoje().size()),
                        painel.concluidosHoje().isEmpty() ? "—"
                                : numeros(painel.concluidosHoje().stream().map(PainelDaCozinha.Conclusao::pedidoId)
                                        .toList())));
        Div kpis = new Div(indicadores);
        kpis.addClassName("card");
        Div esquerda = new Div(Formatos.cartaoComNota("Pedidos atrasados", "enviados ou em preparo", atrasados(painel)),
                Formatos.cartaoComNota("Alertas gravados", "atraso acima de 15 min", alertas(painel)));
        Div direita = new Div(Formatos.cartaoComNota("Carga por estação", "minutos pendentes", cargas(painel)),
                Formatos.cartaoComNota("Conclusão real e prazo", "pedidos concluídos hoje", conclusoes(painel)));
        Div grade = new Div(esquerda, direita);
        grade.addClassName("grid-2");
        conteudo.add(kpis, grade);
    }

    private static Component atrasados(PainelDaCozinha painel) {
        if (painel.atrasados().isEmpty()) {
            return nota("Nenhum pedido atrasado.");
        }
        Tabela tabela = new Tabela("Pedido", "Estado", "Prazo", "Atraso", "Alerta");
        for (PainelDaCozinha.PedidoAtrasado pedido : painel.atrasados()) {
            tabela.linha(destaque(Identificadores.pedido(pedido.pedidoId())), Badge.alerta(pedido.estado()),
                    new Span(Formatos.hora(pedido.prazoPrometido())), new Span(pedido.atrasoMinutos() + " min"),
                    new Span(pedido.comAlerta() ? "gravado" : "até 15 min, não"));
        }
        return tabela;
    }

    private static Component alertas(PainelDaCozinha painel) {
        if (painel.alertas().isEmpty()) {
            return nota("Nenhum alerta gravado.");
        }
        Tabela tabela = new Tabela("Pedido", "Gravado às", "Atraso", "Estação de maior carga");
        for (PainelDaCozinha.Alerta alerta : painel.alertas()) {
            tabela.linha(destaque(Identificadores.pedido(alerta.pedidoId())),
                    new Span(Formatos.diaEHora(alerta.registradoEm())), new Span(alerta.atrasoMinutos() + " min"),
                    new Span(alerta.estacao() + ", " + alerta.cargaMinutos() + " min"));
        }
        return tabela;
    }

    private static Component cargas(PainelDaCozinha painel) {
        if (painel.cargas().isEmpty()) {
            return nota("Nenhuma estação cadastrada.");
        }
        Tabela tabela = new Tabela("Estação", "Capacidade", "Carga", "Itens");
        for (PainelDaCozinha.CargaDaEstacao carga : painel.cargas()) {
            tabela.linha(destaque(carga.estacao()),
                    new Span(carga.capacidade() + (carga.ativa() ? "" : " (inativa)")),
                    new Span(carga.ativa() ? carga.cargaMinutos() + " min" : "—"), new Span(String.valueOf(carga.itens())));
        }
        return tabela;
    }

    private static Component conclusoes(PainelDaCozinha painel) {
        if (painel.concluidosHoje().isEmpty()) {
            return nota("Nenhum pedido concluído hoje.");
        }
        Tabela tabela = new Tabela("Pedido", "Prazo", "Concluído", "Diferença");
        for (PainelDaCozinha.Conclusao conclusao : painel.concluidosHoje()) {
            long diferenca = conclusao.diferencaMinutos();
            String texto = diferenca == 0 ? "no prazo" : Math.abs(diferenca) + " min " + (diferenca > 0 ? "depois" : "antes");
            tabela.linha(destaque(Identificadores.pedido(conclusao.pedidoId())),
                    new Span(Formatos.hora(conclusao.prazoPrometido())), new Span(Formatos.hora(conclusao.concluidoEm())),
                    new Span(texto));
        }
        return tabela;
    }

    private static String numeros(List<String> pedidos) {
        List<String> numeros = pedidos.stream().limit(3).map(Identificadores::pedido).toList();
        if (pedidos.size() > 3) {
            return String.join(", ", numeros) + " e outros";
        }
        return numeros.size() <= 1 ? String.join("", numeros)
                : numeros.subList(0, numeros.size() - 1).stream().collect(Collectors.joining(", "))
                        + " e " + numeros.getLast();
    }

    private static Span destaque(String texto) {
        Span span = new Span(texto);
        span.addClassName("destaque");
        return span;
    }

    private static Paragraph nota(String texto) {
        Paragraph paragrafo = new Paragraph(texto);
        paragrafo.addClassName("vazio-nota");
        return paragrafo;
    }
}
