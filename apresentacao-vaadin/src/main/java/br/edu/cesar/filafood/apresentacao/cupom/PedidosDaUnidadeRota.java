package br.edu.cesar.filafood.apresentacao.cupom;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.cupom.PedidoDaUnidade;
import br.edu.cesar.filafood.aplicacao.cupom.PedidosDaUnidadeServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Busca;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.Identificadores;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;

/** Tela Pedidos do gestor (F10 RN 5 e RN 6): pedidos da unidade por estado e cancelamento com motivo. */
@Route(value = "pedidos", layout = MainLayout.class)
@PageTitle("FilaFood · Pedidos")
public class PedidosDaUnidadeRota extends Div {

    private static final String TODOS = "Estado: todos";
    private static final String TODOS_OS_DIAS = "Todos os dias";
    private static final String HOJE = "Hoje";
    private static final String ONTEM = "Ontem";

    private final PedidosDaUnidadeServicoAplicacao servico;
    private final Cabecalho cabecalho = new Cabecalho("Pedidos", "Pedidos da unidade " + UnidadeDeDemonstracao.NOME
            + ", com o total, o estado e o histórico de cada um.");
    private final Busca busca = new Busca("Buscar por número ou cliente");
    private final Select<String> estado = new Select<>();
    private final Select<String> periodo = new Select<>();
    private final Div lista = new Div();
    private final Paragraph aviso = Formatos.aviso();

    public PedidosDaUnidadeRota(PedidosDaUnidadeServicoAplicacao servico) {
        this.servico = servico;
        busca.campo().setAriaLabel("Buscar por número ou cliente");
        busca.campo().addValueChangeListener(evento -> render());
        estado.setAriaLabel("Filtro por estado");
        estado.setItems(TODOS, "Estado: enviado", "Estado: em preparo", "Estado: concluído", "Estado: recusado",
                "Estado: cancelado");
        estado.setValue(TODOS);
        estado.addClassName("filtro");
        estado.addValueChangeListener(evento -> render());
        periodo.setAriaLabel("Filtro por dia");
        periodo.setItems(TODOS_OS_DIAS, HOJE, ONTEM);
        periodo.setValue(TODOS_OS_DIAS);
        periodo.addClassName("filtro");
        periodo.addValueChangeListener(evento -> render());
        Div barra = new Div(busca, estado, periodo);
        barra.addClassName("barra");
        add(cabecalho, aviso, barra, lista,
                Formatos.rodape("O cliente cancela só o pedido enviado; o gestor cancela o enviado e o em preparo, "
                        + "sempre com motivo. O cancelamento em preparo devolve ao estoque os insumos da baixa, e todo "
                        + "cancelamento antes de concluído libera o uso do cupom."));
        render();
    }

    private void render() {
        List<PedidoDaUnidade> pedidos = servico.listar(UnidadeDeDemonstracao.ID, estadoDoFiltro(), diaDoFiltro());
        String termo = busca.campo().getValue() == null ? "" : busca.campo().getValue().strip().toLowerCase();
        List<PedidoDaUnidade> filtrados = pedidos.stream()
                .filter(pedido -> termo.isEmpty() || Identificadores.pedido(pedido.pedidoId()).contains(termo)
                        || (pedido.cliente() != null && pedido.cliente().toLowerCase().contains(termo)))
                .toList();
        cabecalho.badges(Badge.neutro(pedidos.size() + (pedidos.size() == 1 ? " pedido" : " pedidos")),
                Badge.alerta(contar(pedidos, EstadoDoPedido.ENVIADO) + " enviados"),
                Badge.alerta(contar(pedidos, EstadoDoPedido.EM_PREPARO) + " em preparo"));
        lista.removeAll();
        if (filtrados.isEmpty()) {
            Paragraph vazio = new Paragraph("Nenhum pedido para os filtros escolhidos.");
            vazio.addClassName("vazio-nota");
            lista.add(vazio);
            return;
        }
        Tabela tabela = new Tabela("Pedido", "Cliente", "Modalidade", "Cupom", "Total", "Estado", "Ações");
        for (PedidoDaUnidade pedido : filtrados) {
            Div acoes = new Div(Acao.link("Detalhar", () -> getUI().ifPresent(
                    ui -> ui.navigate(DetalheDoPedidoRota.class, pedido.pedidoId()))));
            acoes.addClassName("acoes");
            if (pedido.estado() == EstadoDoPedido.ENVIADO || pedido.estado() == EstadoDoPedido.EM_PREPARO
                    || pedido.estado() == EstadoDoPedido.CONCLUIDO) {
                acoes.add(Acao.apagada("Cancelar", () -> confirmarCancelamento(pedido)));
            }
            Span numero = new Span(Identificadores.pedido(pedido.pedidoId()));
            numero.addClassName("destaque");
            tabela.linha(numero, new Span(pedido.cliente() == null || pedido.cliente().isBlank() ? "—" : pedido.cliente()),
                    new Span(pedido.modalidade()), new Span(pedido.cupom().orElse("—")),
                    new Span(Formatos.dinheiro(pedido.total())), Formatos.estado(pedido.estado()), acoes);
        }
        lista.add(tabela);
    }

    private void confirmarCancelamento(PedidoDaUnidade pedido) {
        Dialog dialog = new Dialog();
        String numero = Identificadores.pedido(pedido.pedidoId());
        dialog.setHeaderTitle("Cancelar o pedido " + numero);
        Input motivo = Entradas.texto();
        motivo.setAriaLabel("Motivo do cancelamento");
        motivo.setPlaceholder("Ex.: cliente desistiu por telefone");
        Paragraph recusa = Formatos.aviso();
        String consequencia = switch (pedido.estado()) {
            case EM_PREPARO -> "O pedido está em preparo. Cancelar devolve ao estoque os insumos da baixa e libera o "
                    + "uso do cupom, se houver.";
            case ENVIADO -> "O preparo ainda não começou. Cancelar libera o uso do cupom, se houver.";
            default -> "O pedido já foi concluído.";
        };
        dialog.add(new Paragraph(consequencia), new Campo("Motivo do cancelamento", motivo), recusa);
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Confirmar cancelamento", () -> {
            try {
                servico.cancelar(pedido.pedidoId(), motivo.getValue());
                dialog.close();
                Formatos.mostrarSucesso(aviso, "Pedido " + numero + " cancelado. Motivo registrado no histórico.");
                render();
            } catch (RegraDeNegocioException erro) {
                Formatos.mostrarErro(recusa, erro.getMessage());
            }
        }));
        dialog.open();
    }

    private Optional<EstadoDoPedido> estadoDoFiltro() {
        String valor = estado.getValue() == null ? TODOS : estado.getValue();
        for (EstadoDoPedido candidato : EstadoDoPedido.values()) {
            if (valor.equals("Estado: " + candidato.rotulo())) {
                return Optional.of(candidato);
            }
        }
        return Optional.empty();
    }

    private Optional<LocalDate> diaDoFiltro() {
        LocalDate hoje = LocalDate.now(Formatos.FUSO);
        if (HOJE.equals(periodo.getValue())) {
            return Optional.of(hoje);
        }
        return ONTEM.equals(periodo.getValue()) ? Optional.of(hoje.minusDays(1)) : Optional.empty();
    }

    private static long contar(List<PedidoDaUnidade> pedidos, EstadoDoPedido estado) {
        return pedidos.stream().filter(pedido -> pedido.estado() == estado).count();
    }
}
