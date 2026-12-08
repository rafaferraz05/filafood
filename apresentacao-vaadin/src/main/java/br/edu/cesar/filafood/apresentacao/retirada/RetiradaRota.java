package br.edu.cesar.filafood.apresentacao.retirada;

import java.util.List;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.retirada.ItemDaChamada;
import br.edu.cesar.filafood.aplicacao.retirada.RetiradaServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.config.FuncionariosDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.cupom.Formatos;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.Identificadores;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.retirada.RegraDeNegocioException;

/**
 * Retirada do pedido com senha (F14 RN 2 a 5): a lista de chamada da unidade e as ações "Entregar
 * produto" e "Remover produto". O atendente da demonstração é a Ana (seed V910).
 */
@Route(value = "retirada", layout = MainLayout.class)
@PageTitle("FilaFood · Retirada de pedidos")
public class RetiradaRota extends Div {

    private final RetiradaServicoAplicacao servico;
    private final Cabecalho cabecalho = new Cabecalho("Retirada de pedidos", "Pedidos prontos de "
            + UnidadeDeDemonstracao.NOME + " aguardando o cliente. Confira a senha antes de entregar.");
    private final Input senha = Entradas.texto();
    private final Div lista = new Div();
    private final Paragraph aviso = Formatos.aviso();

    public RetiradaRota(RetiradaServicoAplicacao servico) {
        this.servico = servico;
        senha.setAriaLabel("Senha do cliente");
        senha.setPlaceholder("Ex.: 031");
        Div barra = new Div(new Campo("Senha do cliente", senha),
                Acao.primario("Entregar produto", () -> entregar(senha.getValue())));
        barra.addClassName("barra");
        add(cabecalho, aviso, barra, lista,
                Formatos.rodape("O pedido sinalizado como não retirado continua na lista: nada é cancelado "
                        + "automaticamente. Remover tira o pedido da lista, e o produto não é mais entregue por esta senha."));
        render();
    }

    private void entregar(String digitada) {
        try {
            servico.entregar(UnidadeDeDemonstracao.ID, digitada, FuncionariosDeDemonstracao.ATENDENTE_ID);
            senha.clear();
            Formatos.mostrarSucesso(aviso, "Produto entregue para a senha " + digitada.strip() + ".");
        } catch (RegraDeNegocioException recusa) {
            Formatos.mostrarErro(aviso, recusa.getMessage());
        }
        render();
    }

    private void confirmarRemocao(ItemDaChamada item) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Remover a senha " + item.senha() + " da lista");
        Paragraph recusa = Formatos.aviso();
        dialog.add(new Paragraph("O pedido " + Identificadores.pedido(item.pedidoId())
                + " sai da lista de chamada e não poderá mais ser entregue por esta senha."), recusa);
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Remover produto", () -> {
            try {
                servico.remover(UnidadeDeDemonstracao.ID, item.senha(), FuncionariosDeDemonstracao.ATENDENTE_ID);
                dialog.close();
                Formatos.mostrarSucesso(aviso, "Senha " + item.senha() + " removida da lista.");
                render();
            } catch (RegraDeNegocioException erro) {
                Formatos.mostrarErro(recusa, erro.getMessage());
            }
        }));
        dialog.open();
    }

    private void render() {
        List<ItemDaChamada> itens = servico.listaDeChamada(UnidadeDeDemonstracao.ID);
        long naoRetirados = itens.stream().filter(ItemDaChamada::naoRetirado).count();
        cabecalho.badges(Badge.neutro(itens.size() + " aguardando"),
                Badge.alerta(naoRetirados + " não retirados"));
        lista.removeAll();
        if (itens.isEmpty()) {
            Paragraph vazio = new Paragraph("Nenhum pedido aguardando retirada.");
            vazio.addClassName("vazio-nota");
            lista.add(vazio);
            return;
        }
        Tabela tabela = new Tabela("Senha", "Pedido", "Cliente", "Aguardando", "Situação", "Ações");
        for (ItemDaChamada item : itens) {
            Span numero = new Span(item.senha());
            numero.addClassName("destaque");
            Div acoes = new Div(Acao.link("Entregar produto", () -> entregar(item.senha())),
                    Acao.apagada("Remover produto", () -> confirmarRemocao(item)));
            acoes.addClassName("acoes");
            tabela.linha(numero, new Span(Identificadores.pedido(item.pedidoId())),
                    new Span(item.cliente().isBlank() ? "—" : item.cliente()),
                    new Span(item.minutosAguardando() + " min"),
                    item.naoRetirado() ? Badge.alerta("não retirado") : Badge.ok("aguardando"), acoes);
        }
        lista.add(tabela);
    }
}
