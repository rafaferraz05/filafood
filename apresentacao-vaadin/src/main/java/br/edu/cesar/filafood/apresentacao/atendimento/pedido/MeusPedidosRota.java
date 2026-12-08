package br.edu.cesar.filafood.apresentacao.atendimento.pedido;

import java.util.List;
import java.util.stream.Collectors;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoClienteServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoDoCliente;
import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeResumo;
import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.avaliacao.AvaliacaoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.retirada.RetiradaServicoAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.EstadoDoPedido;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Identificadores;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;

@Route(value = "meus-pedidos", layout = MainLayout.class)
@PageTitle("FilaFood · Meus pedidos")
public class MeusPedidosRota extends Div {

    public MeusPedidosRota(SessaoDoCliente cliente, PedidoClienteServicoAplicacao servico,
            UnidadeServicoAplicacao unidades, AvaliacaoServicoAplicacao avaliacoes,
            RetiradaServicoAplicacao retiradas) {
        RouterLink novo = new RouterLink("Montar pedido", MeuPedidoRota.class);
        novo.addClassNames("btn", "btn-primario");
        Div barra = new Div(novo);
        barra.addClassName("barra");
        add(new Cabecalho("Meus pedidos", "Consulte o andamento dos pedidos desta sessão."), barra);

        List<PedidoDoCliente> historico = servico.historico(cliente.id());
        if (historico.isEmpty()) {
            Div vazio = new Div(new Span("Nenhum pedido no histórico."));
            vazio.addClassName("vazio");
            add(vazio);
            return;
        }

        List<UnidadeResumo> cadastradas = unidades.listarParaHistorico();
        Tabela tabela = new Tabela("Pedido", "Unidade", "Itens", "Estado", "Ação");
        tabela.addClassName("tabela-rolavel");
        for (PedidoDoCliente pedido : historico) {
            String id = pedido.id().toString();
            RouterLink detalhe = new RouterLink("Ver pedido", DetalhePedidoRota.class, id);
            detalhe.addClassName("link-acao");
            Div estado = new Div(ExibicaoDoPedido.estado(pedido.estado()));
            if (pedido.motivoRecusa() != null && !pedido.motivoRecusa().isBlank()) {
                estado.add(new Paragraph(pedido.motivoRecusa()));
            }
            // F14 RN 1: o pedido de retirada mostra a senha e em que ponto ela está.
            retiradas.senhaDoPedido(id).ifPresent(senha -> estado.add(ExibicaoDoPedido.senha(senha)));
            Div acoes = new Div(detalhe);
            acoes.addClassName("acoes");
            // F12 RN 1 e RN 3: só pedido concluído é avaliado, uma vez; depois, o cliente revê a avaliação.
            if (pedido.estado() == EstadoDoPedido.CONCLUIDO) {
                boolean avaliado = avaliacoes.doPedido(id).isPresent();
                RouterLink avaliar = new RouterLink(avaliado ? "Ver avaliação" : "Avaliar pedido",
                        AvaliarPedidoRota.class, id);
                avaliar.addClassName("link-acao");
                acoes.add(avaliar);
            }
            String itens = pedido.itens().stream().map(item -> item.quantidade() + " × " + item.nome())
                    .collect(Collectors.joining(", "));
            tabela.linha(new Span(Identificadores.pedido(id)),
                    new Span(ExibicaoDoPedido.unidade(pedido.unidadeId(), cadastradas)), new Span(itens), estado, acoes);
        }
        Paragraph rodape = new Paragraph("O estado Concluído indica que o preparo terminou.");
        rodape.addClassName("rodape");
        add(tabela, rodape);
    }
}
