package br.edu.cesar.filafood.apresentacao.atendimento.pedido;

import java.util.List;
import java.util.UUID;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.RouterLink;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeResumo;
import br.edu.cesar.filafood.aplicacao.retirada.SenhaDoPedido;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.dominio.atendimento.EstadoDoPedido;

final class ExibicaoDoPedido {

    private ExibicaoDoPedido() {
    }

    static Section cartao(String titulo, Component... conteudo) {
        Div cabecalho = new Div(new Span(titulo));
        cabecalho.addClassName("card-titulo");
        Div corpo = new Div(conteudo);
        corpo.addClassName("card-corpo");
        Section cartao = new Section(cabecalho, corpo);
        cartao.addClassName("card");
        return cartao;
    }

    static Span estado(EstadoDoPedido estado) {
        return switch (estado) {
            case RASCUNHO -> Badge.neutro("rascunho");
            case ENVIADO -> Badge.ok("enviado");
            case EM_PREPARO -> Badge.repor("em preparo");
            case CONCLUIDO -> Badge.ok("concluído");
            case RECUSADO -> Badge.alerta("recusado");
            case CANCELADO -> Badge.neutro("cancelado");
        };
    }

    static String unidade(UUID id, List<UnidadeResumo> unidades) {
        return unidades.stream().filter(unidade -> unidade.id().equals(id)).map(UnidadeResumo::nome)
                .findFirst().orElse("Não atribuída");
    }

    /** F14 RN 1: a senha de retirada do pedido e em que ponto ela está. */
    static Paragraph senha(SenhaDoPedido senha) {
        String situacao = switch (senha.estado()) {
            case AGUARDANDO_PREPARO -> "em preparo";
            case AGUARDANDO_RETIRADA -> "pronto: apresente a senha na unidade";
            case ENTREGUE -> "retirado";
            case REMOVIDA -> "removido da lista de retirada";
        };
        Paragraph texto = new Paragraph("Senha " + senha.senha() + " · " + situacao);
        texto.addClassName("destaque");
        return texto;
    }

    static RouterLink historico() {
        RouterLink link = new RouterLink("Meus pedidos", MeusPedidosRota.class);
        link.addClassNames("btn", "btn-claro");
        return link;
    }
}
