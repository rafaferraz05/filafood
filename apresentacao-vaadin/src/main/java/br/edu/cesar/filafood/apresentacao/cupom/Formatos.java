package br.edu.cesar.filafood.apresentacao.cupom;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.component.html.Span;

import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;

/**
 * Formatos e blocos de tela das F10 e F11, sobre as classes do protótipo (card, kpi, aviso). As horas
 * são as de Recife, o fuso das unidades e dos protótipos.
 */
public final class Formatos {

    public static final ZoneId FUSO = ZoneId.of("America/Recife");
    private static final Locale BRASIL = Locale.of("pt", "BR");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm").withZone(FUSO);
    private static final DateTimeFormatter DIA_E_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(FUSO);
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Formatos() {
    }

    public static String dinheiro(BigDecimal valor) {
        if (valor == null) {
            return "—";
        }
        NumberFormat formato = NumberFormat.getCurrencyInstance(BRASIL);
        return formato.format(valor).replace(' ', ' ');
    }

    public static String hora(Instant instante) {
        return instante == null ? "—" : HORA.format(instante);
    }

    public static String diaEHora(Instant instante) {
        return instante == null ? "—" : DIA_E_HORA.format(instante);
    }

    public static String data(LocalDate data) {
        return data == null ? "" : DATA.format(data);
    }

    /** Data digitada como dd/mm/aaaa; vazia ou inválida vira nula, e o domínio recusa com a mensagem. */
    public static LocalDate lerData(String texto) {
        try {
            return texto == null || texto.isBlank() ? null : LocalDate.parse(texto.strip(), DATA);
        } catch (DateTimeParseException invalida) {
            return null;
        }
    }

    /** Valor digitado com vírgula ou ponto; vazio vira nulo. */
    public static BigDecimal lerValor(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpo = texto.strip().replace("R$", "").strip();
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(',', '.');
        }
        try {
            return new BigDecimal(limpo);
        } catch (NumberFormatException invalido) {
            throw new NumberFormatException("informe um valor numérico");
        }
    }

    /** Inteiro digitado; vazio ou inválido vira zero, que o domínio recusa com a mensagem da regra. */
    public static int lerInteiro(String texto) {
        try {
            return texto == null || texto.isBlank() ? 0 : Integer.parseInt(texto.strip());
        } catch (NumberFormatException invalido) {
            return 0;
        }
    }

    public static Section cartao(String titulo, Component... conteudo) {
        return cartaoComNota(titulo, "", conteudo);
    }

    /** Cartão com a nota à direita do título (`.card-titulo .dir` do protótipo). */
    public static Section cartaoComNota(String titulo, String nota, Component... conteudo) {
        Div cabecalho = new Div(new Span(titulo));
        cabecalho.addClassName("card-titulo");
        if (!nota.isBlank()) {
            Span dir = new Span(nota);
            dir.addClassName("dir");
            cabecalho.add(dir);
        }
        Div corpo = new Div(conteudo);
        corpo.addClassName("card-corpo");
        Section cartao = new Section(cabecalho, corpo);
        cartao.addClassName("card");
        return cartao;
    }

    /** Célula com a linha secundária do protótipo: a classe unidade quebra a linha em fonte menor. */
    public static Span duasLinhas(String principal, String nota) {
        Span segunda = new Span(nota);
        segunda.addClassName("unidade");
        // A linha principal em span próprio: o texto dela fica inteiro para leitores e testes.
        return new Span(new Span(principal), segunda);
    }

    public static Div kpi(String rotulo, String valor, String nota) {
        Div kpi = new Div();
        kpi.addClassName("kpi");
        Div r = new Div();
        r.addClassName("kpi-rotulo");
        r.setText(rotulo);
        Div v = new Div();
        v.addClassName("kpi-valor");
        v.setText(valor);
        Div n = new Div();
        n.addClassName("kpi-nota");
        n.setText(nota);
        kpi.add(r, v, n);
        return kpi;
    }

    public static Div kpis(Component... itens) {
        Div kpis = new Div(itens);
        kpis.addClassName("kpis");
        return kpis;
    }

    public static Paragraph aviso() {
        Paragraph aviso = new Paragraph();
        aviso.getElement().setAttribute("role", "alert");
        aviso.setVisible(false);
        return aviso;
    }

    public static void mostrarErro(Paragraph aviso, String mensagem) {
        aviso.setClassName("aviso-erro");
        aviso.getElement().setAttribute("role", "alert");
        aviso.setText(mensagem);
        aviso.setVisible(true);
    }

    public static void mostrarSucesso(Paragraph aviso, String mensagem) {
        aviso.setClassName("vazio-nota");
        aviso.getElement().setAttribute("role", "status");
        aviso.setText(mensagem);
        aviso.setVisible(true);
    }

    public static Paragraph rodape(String texto) {
        Paragraph rodape = new Paragraph(texto);
        rodape.addClassName("rodape");
        return rodape;
    }

    public static Span estado(EstadoDoPedido estado) {
        return switch (estado) {
            case ENVIADO -> Badge.ok("enviado");
            case EM_PREPARO -> Badge.repor("em preparo");
            case CONCLUIDO -> Badge.ok("concluído");
            case RECUSADO -> Badge.alerta("recusado");
            case CANCELADO -> Badge.neutro("cancelado");
        };
    }
}
