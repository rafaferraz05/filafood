package br.edu.cesar.filafood.apresentacao.preparo;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeResumo;
import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.preparo.EstacaoResumo;
import br.edu.cesar.filafood.aplicacao.preparo.EstacaoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.preparo.FilaDaCozinha;
import br.edu.cesar.filafood.aplicacao.preparo.FilaDePreparoServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.cupom.Formatos;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Identificadores;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;

/**
 * Tela Fila de preparo da cozinha (F11 RN 4 e RN 5): os pedidos enviados na ordem da fila, o início do
 * preparo com a baixa do estoque da F1 e os itens que cada estação marca prontos. A ordem é
 * recalculada a cada consulta.
 */
@Route(value = "fila-de-preparo", layout = MainLayout.class)
@PageTitle("FilaFood · Fila de preparo")
public class FilaDePreparoRota extends Div {

    private static final DateTimeFormatter DIA_COMPLETO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")
            .withZone(Formatos.FUSO);
    private static final EstacaoResumo TODAS = new EstacaoResumo("", "Todas as estações", 0, true, 0, 0);

    private final FilaDePreparoServicoAplicacao fila;
    private final EstacaoServicoAplicacao estacoes;
    private final Select<UnidadeResumo> unidade = new Select<>();
    private final Select<EstacaoResumo> estacao = new Select<>();
    private final Div topo = new Div();
    private final Div conteudo = new Div();
    private final Paragraph aviso = Formatos.aviso();

    public FilaDePreparoRota(FilaDePreparoServicoAplicacao fila, EstacaoServicoAplicacao estacoes,
            UnidadeServicoAplicacao unidades) {
        this.fila = fila;
        this.estacoes = estacoes;
        List<UnidadeResumo> cadastradas = unidades.listar();
        unidade.setId("unidade-da-fila");
        unidade.setAriaLabel("Unidade da cozinha");
        unidade.setItems(cadastradas);
        unidade.setItemLabelGenerator(UnidadeResumo::nome);
        unidade.addClassName("filtro");
        cadastradas.stream().filter(opcao -> opcao.id().toString().equals(UnidadeDeDemonstracao.ID)).findFirst()
                .or(() -> cadastradas.stream().findFirst()).ifPresent(unidade::setValue);
        unidade.addValueChangeListener(evento -> {
            aviso.setVisible(false);
            carregarEstacoes();
            render();
        });
        estacao.setId("estacao-da-fila");
        estacao.setAriaLabel("Estação");
        estacao.setItemLabelGenerator(EstacaoResumo::nome);
        estacao.addClassName("filtro");
        estacao.addValueChangeListener(evento -> {
            if (evento.isFromClient()) {
                aviso.setVisible(false);
                render();
            }
        });
        carregarEstacoes();
        Div barra = new Div(unidade, estacao, Acao.claro("Atualizar fila", () -> {
            aviso.setVisible(false);
            render();
        }));
        barra.addClassName("barra");
        add(topo, aviso, barra, conteudo, Formatos.rodape("Primeiro os atrasados, do mais atrasado para o menos; "
                + "depois a menor folga; em empate, o pedido com menos itens; persistindo, o que chegou antes. A ordem é "
                + "recalculada a cada consulta. Iniciar o preparo aciona a baixa do estoque; recusada a baixa, o pedido é "
                + "recusado com o motivo e o uso do cupom é liberado."));
        render();
    }

    private void carregarEstacoes() {
        List<EstacaoResumo> opcoes = new java.util.ArrayList<>();
        opcoes.add(TODAS);
        opcoes.addAll(estacoes.listar(unidadeId()).stream().filter(EstacaoResumo::ativa).toList());
        estacao.setItems(opcoes);
        estacao.setValue(TODAS);
    }

    private void render() {
        Optional<EstacaoResumo> daEstacao = Optional.ofNullable(estacao.getValue()).filter(opcao -> !opcao.id().isBlank());
        FilaDaCozinha atual = fila.consultar(unidadeId(), daEstacao.map(EstacaoResumo::id));
        String quando = DIA_COMPLETO.format(atual.consultadaEm());
        String nomeDaUnidade = unidade.getValue() == null ? UnidadeDeDemonstracao.NOME : unidade.getValue().nome();
        Cabecalho novo = daEstacao
                .map(opcao -> new Cabecalho("Fila da " + opcao.nome(), "Capacidade " + opcao.capacidade()
                        + " · carga de " + opcao.cargaMinutos() + " min · " + quando + "."))
                .orElseGet(() -> new Cabecalho("Fila de preparo", "Cozinha da unidade " + nomeDaUnidade + ", em "
                        + quando + "."));
        long itensEmPreparo = atual.emPreparo().stream().filter(item -> !item.pronto()).count();
        novo.badges(Badge.neutro(atual.fila().size() + (daEstacao.isPresent() ? " na fila da estação" : " na fila")),
                Badge.repor(atual.atrasados() + (atual.atrasados() == 1 ? " atrasado" : " atrasados")),
                Badge.alerta(itensEmPreparo + (itensEmPreparo == 1 ? " item em preparo" : " itens em preparo")));
        topo.removeAll();
        topo.add(novo);
        conteudo.removeAll();
        if (atual.fila().isEmpty() && atual.emPreparo().isEmpty()) {
            Paragraph vazio = new Paragraph("Nenhum pedido aguardando ou em preparo. Os pedidos enviados aparecem aqui, "
                    + "na ordem em que devem ser preparados.");
            vazio.addClassName("vazio-nota");
            conteudo.add(Formatos.cartao("Nenhum pedido na fila", vazio));
            return;
        }
        conteudo.add(Formatos.cartaoComNota(daEstacao.isPresent() ? "Fila da estação" : "Fila de preparo",
                daEstacao.isPresent() ? "mesma ordem da fila geral" : "pedidos enviados, na ordem da F11 RN 4",
                tabelaDaFila(atual)));
        conteudo.add(Formatos.cartaoComNota(daEstacao.isPresent() ? "Itens em preparo na estação" : "Itens em preparo",
                "cada estação marca os seus itens prontos", tabelaDosItens(atual)));
    }

    private Div tabelaDaFila(FilaDaCozinha atual) {
        if (atual.fila().isEmpty()) {
            return nota("Nenhum pedido enviado aguardando o início do preparo.");
        }
        Tabela tabela = new Tabela("#", "Pedido", "Chegada", "Prazo prometido", "Folga", "Itens por estação", "Ações");
        int posicao = 1;
        for (FilaDaCozinha.PedidoNaFila pedido : atual.fila()) {
            String numero = Identificadores.pedido(pedido.pedidoId());
            Span celulaDoPedido = Formatos.duasLinhas(numero, pedido.destino());
            celulaDoPedido.addClassName("destaque");
            Span folga = pedido.atrasado()
                    ? comNota(Badge.repor("atrasado"), "folga de −" + Math.abs(pedido.folga()) + " min")
                    : new Span(pedido.folga() + " min");
            String itens = pedido.itensPorEstacao().stream()
                    .map(grupo -> grupo.estacao() + ": " + String.join(", ", grupo.itens()))
                    .collect(Collectors.joining(" · "));
            Div acoes = new Div(Acao.link("Iniciar preparo", () -> iniciar(pedido.pedidoId(), numero)));
            acoes.addClassName("acoes");
            tabela.linha(new Span(String.valueOf(posicao++)), celulaDoPedido, new Span(Formatos.hora(pedido.chegada())),
                    new Span(Formatos.hora(pedido.prazoPrometido())), folga, new Span(itens), acoes);
        }
        return tabela;
    }

    private Div tabelaDosItens(FilaDaCozinha atual) {
        if (atual.emPreparo().isEmpty()) {
            return nota("Nenhum item em preparo.");
        }
        Tabela tabela = new Tabela("Pedido", "Item", "Estação", "Prazo prometido", "Situação", "Ações");
        for (FilaDaCozinha.ItemEmPreparo item : atual.emPreparo()) {
            String numero = Identificadores.pedido(item.pedidoId());
            Span celulaDoPedido = new Span(numero);
            celulaDoPedido.addClassName("destaque");
            Span situacao = item.pronto() ? Badge.ok("pronto") : item.atrasado() ? Badge.repor("atrasado")
                    : Badge.neutro("no prazo");
            Div acoes = new Div();
            acoes.addClassName("acoes");
            if (!item.pronto()) {
                acoes.add(Acao.link("Marcar pronto", () -> marcarPronto(item, numero)));
            }
            tabela.linha(celulaDoPedido, new Span(item.item()), new Span(item.estacao()),
                    new Span(Formatos.hora(item.prazoPrometido())), situacao, acoes);
        }
        return tabela;
    }

    private void iniciar(String pedidoId, String numero) {
        tentar(() -> fila.iniciar(pedidoId)).ifPresent(recusa -> recusa.ifPresentOrElse(
                motivo -> Formatos.mostrarErro(aviso, "O preparo do " + numero + " não começou: " + motivo
                        + ". O pedido foi recusado com esse motivo e nenhuma baixa foi gravada."),
                () -> Formatos.mostrarSucesso(aviso, "Preparo do " + numero + " iniciado às "
                        + Formatos.hora(Instant.now()) + ". A baixa dos insumos foi aceita e o pedido saiu da fila.")));
        render();
    }

    private void marcarPronto(FilaDaCozinha.ItemEmPreparo item, String numero) {
        tentar(() -> fila.marcarPronto(item.pedidoId(), item.itemId(), item.estacaoId())).ifPresent(concluiu ->
                Formatos.mostrarSucesso(aviso, concluiu
                        ? "Último item pronto: o pedido " + numero + " foi concluído."
                        : item.item() + " do " + numero + " pronto na " + item.estacao() + "."));
        render();
    }

    /** As recusas chegam da F11, da baixa da F1 e do encaminhamento à entrega da F2; todas viram aviso. */
    private <T> Optional<T> tentar(Supplier<T> acao) {
        try {
            return Optional.of(acao.get());
        } catch (br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException
                | br.edu.cesar.filafood.dominio.estoque.RegraDeNegocioException
                | br.edu.cesar.filafood.dominio.entrega.RegraDeNegocioException recusa) {
            Formatos.mostrarErro(aviso, recusa.getMessage());
            return Optional.empty();
        }
    }

    private String unidadeId() {
        return unidade.getValue() == null ? UnidadeDeDemonstracao.ID : unidade.getValue().id().toString();
    }

    private static Span comNota(Span principal, String nota) {
        Span segunda = new Span(nota);
        segunda.addClassName("unidade");
        Span celula = new Span(principal, segunda);
        return celula;
    }

    private static Div nota(String texto) {
        Paragraph paragrafo = new Paragraph(texto);
        paragrafo.addClassName("vazio-nota");
        return new Div(paragrafo);
    }
}
