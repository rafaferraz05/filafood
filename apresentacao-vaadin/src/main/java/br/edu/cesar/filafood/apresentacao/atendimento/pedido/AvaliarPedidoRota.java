package br.edu.cesar.filafood.apresentacao.atendimento.pedido;

import java.util.List;
import java.util.UUID;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoClienteServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoDoCliente;
import br.edu.cesar.filafood.aplicacao.avaliacao.AvaliacaoDoPedido;
import br.edu.cesar.filafood.aplicacao.avaliacao.AvaliacaoServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.cupom.Formatos;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.Identificadores;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.dominio.atendimento.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.avaliacao.RegraDeNegocioException;

/**
 * Avaliação do pedido pelo cliente (F12 RN 1 a 3). Fica ao lado das telas do pedido para usar a
 * mesma sessão do cliente: só o próprio cliente avalia, só pedido concluído, uma vez por pedido.
 */
@Route(value = "meus-pedidos/avaliar", layout = MainLayout.class)
@PageTitle("FilaFood · Avaliar pedido")
public class AvaliarPedidoRota extends Div implements HasUrlParameter<String> {

    private final SessaoDoCliente cliente;
    private final PedidoClienteServicoAplicacao pedidos;
    private final AvaliacaoServicoAplicacao avaliacoes;

    public AvaliarPedidoRota(SessaoDoCliente cliente, PedidoClienteServicoAplicacao pedidos,
            AvaliacaoServicoAplicacao avaliacoes) {
        this.cliente = cliente;
        this.pedidos = pedidos;
        this.avaliacoes = avaliacoes;
    }

    @Override
    public void setParameter(BeforeEvent evento, String parametro) {
        mostrar(parametro, null);
    }

    private void mostrar(String parametro, String erro) {
        removeAll();
        add(new Cabecalho("Avaliar pedido", "Conte como foi o seu pedido. A nota ajuda a unidade a melhorar."));
        Div acoes = new Div(ExibicaoDoPedido.historico());
        acoes.addClassName("acoes-form");
        PedidoDoCliente pedido;
        try {
            pedido = pedidos.obter(cliente.id(), UUID.fromString(parametro));
        } catch (IllegalArgumentException recusa) {
            add(aviso("pedido não encontrado para este cliente"), acoes);
            return;
        }
        String itens = pedido.itens().stream().map(item -> item.quantidade() + " × " + item.nome())
                .collect(java.util.stream.Collectors.joining(", "));
        add(Formatos.cartao("Pedido " + Identificadores.pedido(pedido.id().toString()), new Paragraph(itens),
                ExibicaoDoPedido.estado(pedido.estado())));
        if (erro != null) {
            add(aviso(erro));
        }
        var existente = avaliacoes.doPedido(pedido.id().toString());
        if (existente.isPresent()) {
            add(avaliacaoRegistrada(existente.get()));
        } else if (pedido.estado() != EstadoDoPedido.CONCLUIDO) {
            add(aviso("só pedidos concluídos podem ser avaliados"));
        } else {
            add(formulario(pedido));
        }
        add(acoes);
    }

    private Div formulario(PedidoDoCliente pedido) {
        Select<String> nota = new Select<>();
        nota.setAriaLabel("Nota de 1 a 5");
        nota.setItems("1", "2", "3", "4", "5");
        nota.setItemLabelGenerator(valor -> valor + (valor.equals("1") ? " — ruim" : valor.equals("5") ? " — ótimo" : ""));
        Input comentario = Entradas.texto();
        comentario.setAriaLabel("Comentário");
        comentario.setPlaceholder("Opcional, até 500 caracteres");
        Div formulario = new Div(new Campo("Nota (1 a 5)", nota), new Campo("Comentário", comentario),
                Acao.primario("Enviar avaliação", () -> {
                    try {
                        avaliacoes.registrar(cliente.id().toString(), pedido.id().toString(),
                                nota.getValue() == null ? "" : nota.getValue(), comentario.getValue());
                        mostrar(pedido.id().toString(), null);
                    } catch (RegraDeNegocioException recusa) {
                        mostrar(pedido.id().toString(), recusa.getMessage());
                    }
                }));
        formulario.addClassName("acoes-form");
        return formulario;
    }

    private static Div avaliacaoRegistrada(AvaliacaoDoPedido avaliacao) {
        Div caixa = new Div(Badge.ok("Nota " + avaliacao.nota() + " de 5"),
                new Span(" avaliado em " + Formatos.diaEHora(avaliacao.registradaEm())));
        if (avaliacao.comentario() != null && !avaliacao.comentario().isBlank()) {
            caixa.add(new Paragraph("“" + avaliacao.comentario() + "”"));
        }
        caixa.add(Formatos.rodape("Obrigado! Cada pedido é avaliado uma única vez."));
        return caixa;
    }

    private static Paragraph aviso(String mensagem) {
        Paragraph aviso = new Paragraph(mensagem);
        aviso.addClassName("aviso-erro");
        aviso.getElement().setAttribute("role", "alert");
        return aviso;
    }
}
