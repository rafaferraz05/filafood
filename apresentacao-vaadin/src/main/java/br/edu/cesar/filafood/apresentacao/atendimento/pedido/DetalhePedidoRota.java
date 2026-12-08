package br.edu.cesar.filafood.apresentacao.atendimento.pedido;

import java.util.UUID;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoClienteServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoDoCliente;
import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.avaliacao.AvaliacaoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.retirada.RetiradaServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.cupom.ValoresDoPedido;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Identificadores;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.atendimento.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;

@Route(value = "meus-pedidos/pedido", layout = MainLayout.class)
@PageTitle("FilaFood · Detalhe do pedido")
public class DetalhePedidoRota extends Div implements HasUrlParameter<String> {

    private final SessaoDoCliente cliente;
    private final PedidoClienteServicoAplicacao servico;
    private final UnidadeServicoAplicacao unidades;
    private final AvaliacaoServicoAplicacao avaliacoes;
    private final RetiradaServicoAplicacao retiradas;

    public DetalhePedidoRota(SessaoDoCliente cliente, PedidoClienteServicoAplicacao servico,
            UnidadeServicoAplicacao unidades, AvaliacaoServicoAplicacao avaliacoes,
            RetiradaServicoAplicacao retiradas) {
        this.cliente = cliente;
        this.servico = servico;
        this.unidades = unidades;
        this.avaliacoes = avaliacoes;
        this.retiradas = retiradas;
    }

    @Override
    public void setParameter(BeforeEvent evento, String parametro) {
        mostrar(parametro);
    }

    private void mostrar(String parametro) {
        removeAll();
        add(new Cabecalho("Detalhe do pedido", "Composição e estado do pedido."));
        Div acoes = new Div(ExibicaoDoPedido.historico());
        acoes.addClassName("acoes-form");
        try {
            PedidoDoCliente pedido = servico.obter(cliente.id(), UUID.fromString(parametro));
            renderizar(pedido);
            if (pedido.estado() == EstadoDoPedido.ENVIADO) {
                acoes.add(Acao.perigo("Cancelar pedido", () -> confirmarCancelamento(pedido.id())));
            }
            // F12 RN 1 e RN 3: avaliar o pedido concluído, uma única vez.
            if (pedido.estado() == EstadoDoPedido.CONCLUIDO) {
                boolean avaliado = avaliacoes.doPedido(pedido.id().toString()).isPresent();
                RouterLink avaliar = new RouterLink(avaliado ? "Ver avaliação" : "Avaliar pedido",
                        AvaliarPedidoRota.class, pedido.id().toString());
                avaliar.addClassNames("btn", "btn-primario");
                acoes.add(avaliar);
            }
        } catch (IllegalArgumentException recusa) {
            add(aviso("pedido não encontrado para este cliente"));
        }
        add(acoes);
    }

    private void confirmarCancelamento(UUID pedidoId) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Cancelar pedido");
        dialog.add(new Paragraph("Você pode cancelar enquanto o preparo ainda não começou."));
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Confirmar cancelamento", () -> {
            dialog.close();
            try {
                servico.cancelar(cliente.id(), pedidoId);
                mostrar(pedidoId.toString());
            } catch (RegraDeNegocioException recusa) {
                mostrar(pedidoId.toString());
                add(aviso(recusa.getMessage()));
            }
        }));
        dialog.open();
    }

    private void renderizar(PedidoDoCliente pedido) {
        if (pedido.motivoRecusa() != null && !pedido.motivoRecusa().isBlank()) {
            add(aviso(pedido.motivoRecusa()));
        }
        String unidade = ExibicaoDoPedido.unidade(pedido.unidadeId(), unidades.listarParaHistorico());
        Tabela tabela = new Tabela("Produto", "Quantidade");
        tabela.addClassName("tabela-rolavel");
        for (PedidoDoCliente.Item item : pedido.itens()) {
            tabela.linha(new Span(item.nome()), new Span(String.valueOf(item.quantidade())));
        }

        Div grade = new Div(ExibicaoDoPedido.cartao("Pedido " + Identificadores.pedido(pedido.id().toString()),
                new Paragraph("Cliente: " + pedido.nome()), new Paragraph("Endereço: " + (pedido.endereco() == null || pedido.endereco().isBlank()
                        ? "retirada na unidade" : pedido.endereco())),
                new Paragraph("Região: " + pedido.regiao()), new Paragraph("Unidade: " + unidade),
                ExibicaoDoPedido.estado(pedido.estado())), ExibicaoDoPedido.cartao("Itens do pedido", tabela));
        // F14 RN 1: senha de retirada do pedido, quando ele é de retirada.
        retiradas.senhaDoPedido(pedido.id().toString()).ifPresent(senha -> add(ExibicaoDoPedido.senha(senha)));
        grade.addClassName("grid-2");
        add(grade);
        // F10 e F11: valores gravados no envio, cupom, histórico de estados e prazo prometido.
        servico.valores(cliente.id(), pedido.id()).ifPresent(detalhe -> {
            Div acompanhamento = new Div(new Div(ValoresDoPedido.cupom(detalhe)),
                    new Div(ValoresDoPedido.historico(detalhe)));
            acompanhamento.addClassName("grid-2");
            add(ValoresDoPedido.valores(detalhe), acompanhamento);
        });
    }

    private static Paragraph aviso(String mensagem) {
        Paragraph aviso = new Paragraph(mensagem);
        aviso.addClassName("aviso-erro");
        aviso.getElement().setAttribute("role", "alert");
        return aviso;
    }
}
