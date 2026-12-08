package br.edu.cesar.filafood.apresentacao.cupom;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

import br.edu.cesar.filafood.aplicacao.cupom.DetalheDoPedido;
import br.edu.cesar.filafood.aplicacao.cupom.PedidosDaUnidadeServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Identificadores;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;

/** Tela Detalhe do pedido do gestor (F10 RN 4 e RN 5): itens, cupom, valores, prazo e histórico. */
@Route(value = "pedidos/pedido", layout = MainLayout.class)
@PageTitle("FilaFood · Detalhe do pedido")
public class DetalheDoPedidoRota extends Div implements HasUrlParameter<String> {

    private final PedidosDaUnidadeServicoAplicacao servico;

    public DetalheDoPedidoRota(PedidosDaUnidadeServicoAplicacao servico) {
        this.servico = servico;
    }

    @Override
    public void setParameter(BeforeEvent evento, String pedidoId) {
        removeAll();
        RouterLink voltar = new RouterLink("Voltar aos pedidos", PedidosDaUnidadeRota.class);
        voltar.addClassNames("btn", "btn-claro");
        Div acoes = new Div(voltar);
        acoes.addClassName("acoes-form");
        try {
            DetalheDoPedido detalhe = servico.detalhar(pedidoId);
            Cabecalho cabecalho = new Cabecalho("Pedido " + Identificadores.pedido(detalhe.pedidoId()),
                    ValoresDoPedido.resumo(detalhe));
            cabecalho.badges(Formatos.estado(detalhe.estado()), Badge.neutro(detalhe.cupom().orElse("sem cupom")));
            add(cabecalho);
            if (detalhe.motivo() != null && !detalhe.motivo().isBlank()) {
                Paragraph motivo = new Paragraph(detalhe.motivo());
                motivo.addClassName("aviso-erro");
                motivo.getElement().setAttribute("role", "alert");
                add(motivo);
            }
            Div esquerda = new Div(ValoresDoPedido.itens(detalhe), ValoresDoPedido.cupom(detalhe));
            Div grade = new Div(esquerda, new Div(ValoresDoPedido.historico(detalhe)));
            grade.addClassName("grid-2");
            add(ValoresDoPedido.valores(detalhe), grade, Formatos.rodape("Na entrega, o total exibido no envio soma "
                    + "a taxa estimada. O total final usa a taxa gravada no despacho."));
        } catch (RegraDeNegocioException | IllegalArgumentException naoEncontrado) {
            add(new Cabecalho("Detalhe do pedido", "Pedido não encontrado na unidade."));
        }
        add(acoes);
    }
}
