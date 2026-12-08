package br.edu.cesar.filafood.apresentacao.preparo;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.preparo.ConfiguracaoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.preparo.EstacaoResumo;
import br.edu.cesar.filafood.aplicacao.preparo.EstacaoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.preparo.ProdutoDoPreparo;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.cupom.Formatos;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Busca;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;

/** Tela Estações (F11 RN 1): cadastro, capacidade, carga atual, desativação e reativação. */
@Route(value = "estacoes", layout = MainLayout.class)
@PageTitle("FilaFood · Estações")
public class EstacoesRota extends Div {

    private static final String TODAS = "Estado: todas";
    private static final String ATIVA = "Estado: ativa";
    private static final String INATIVA = "Estado: inativa";

    private final EstacaoServicoAplicacao servico;
    private final ConfiguracaoServicoAplicacao configuracoes;
    private final Cabecalho cabecalho = new Cabecalho("Estações", "Estações de preparo da cozinha da unidade "
            + UnidadeDeDemonstracao.NOME + ", com a carga atual.");
    private final Busca busca = new Busca("Buscar pelo nome");
    private final Select<String> filtro = new Select<>();
    private final Div lista = new Div();
    private final Paragraph aviso = Formatos.aviso();

    public EstacoesRota(EstacaoServicoAplicacao servico, ConfiguracaoServicoAplicacao configuracoes) {
        this.servico = servico;
        this.configuracoes = configuracoes;
        busca.campo().setAriaLabel("Buscar pelo nome");
        busca.campo().addValueChangeListener(evento -> render());
        filtro.setAriaLabel("Filtro por estado");
        filtro.setItems(TODAS, ATIVA, INATIVA);
        filtro.setValue(TODAS);
        filtro.addClassName("filtro");
        filtro.addValueChangeListener(evento -> render());
        Div barra = new Div(busca, filtro, Acao.primario("Nova estação", () -> abrirFormulario(null)));
        barra.addClassName("barra");
        add(cabecalho, aviso, barra, lista, Formatos.rodape("A carga é a soma, em minutos, do tempo de preparo dos "
                + "itens da estação que ainda não estão prontos, em pedidos enviados ou em preparo. Estação com itens "
                + "na fila não pode ser desativada; inativa, não recebe produtos novos."));
        render();
    }

    private void render() {
        List<EstacaoResumo> estacoes = servico.listar(UnidadeDeDemonstracao.ID);
        Map<String, String> produtos = configuracoes.listar(UnidadeDeDemonstracao.ID).stream()
                .filter(produto -> produto.estacaoId().isPresent())
                .collect(Collectors.groupingBy(produto -> produto.estacaoId().orElseThrow(),
                        Collectors.mapping(ProdutoDoPreparo::nome, Collectors.joining(", "))));
        long ativas = estacoes.stream().filter(EstacaoResumo::ativa).count();
        cabecalho.badges(Badge.neutro(estacoes.size() + (estacoes.size() == 1 ? " estação" : " estações")),
                Badge.ok(ativas + (ativas == 1 ? " ativa" : " ativas")));
        String termo = busca.campo().getValue() == null ? "" : busca.campo().getValue().strip().toLowerCase();
        List<EstacaoResumo> filtradas = estacoes.stream()
                .filter(estacao -> termo.isEmpty() || estacao.nome().toLowerCase().contains(termo))
                .filter(estacao -> !ATIVA.equals(filtro.getValue()) || estacao.ativa())
                .filter(estacao -> !INATIVA.equals(filtro.getValue()) || !estacao.ativa())
                .toList();
        lista.removeAll();
        if (filtradas.isEmpty()) {
            Paragraph vazio = new Paragraph(estacoes.isEmpty() ? "Nenhuma estação cadastrada na unidade."
                    : "Nenhuma estação para os filtros escolhidos.");
            vazio.addClassName("vazio-nota");
            lista.add(vazio);
            return;
        }
        Tabela tabela = new Tabela("Estação", "Capacidade", "Carga atual", "Itens na fila", "Estado", "Ações");
        for (EstacaoResumo estacao : filtradas) {
            Div acoes = new Div();
            acoes.addClassName("acoes");
            if (estacao.ativa()) {
                acoes.add(Acao.link("Editar", () -> abrirFormulario(estacao)),
                        Acao.apagada("Desativar", () -> confirmarDesativacao(estacao, produtos)));
            } else {
                acoes.add(Acao.link("Reativar", () -> reativar(estacao)));
            }
            Span nome = Formatos.duasLinhas(estacao.nome(), produtos.getOrDefault(estacao.id(), "sem produtos"));
            nome.addClassName("destaque");
            tabela.linha(nome, new Span(estacao.capacidade() + " ao mesmo tempo"),
                    new Span(estacao.cargaMinutos() + " min"), new Span(String.valueOf(estacao.itensPendentes())),
                    estacao.ativa() ? Badge.ok("ativa") : Badge.neutro("inativa"), acoes);
        }
        lista.add(tabela);
    }

    private void abrirFormulario(EstacaoResumo existente) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(existente == null ? "Nova estação" : "Editar " + existente.nome());
        Input nome = Entradas.texto();
        nome.setAriaLabel("Nome");
        Input capacidade = Entradas.texto();
        capacidade.setAriaLabel("Capacidade");
        capacidade.getElement().setAttribute("inputmode", "numeric");
        if (existente != null) {
            nome.setValue(existente.nome());
            capacidade.setValue(String.valueOf(existente.capacidade()));
        }
        Paragraph explicacao = new Paragraph("Capacidade são as unidades de produto preparadas ao mesmo tempo. No prazo "
                + "prometido, o tempo na estação é o tempo dos itens dividido pela capacidade, arredondado para cima.");
        explicacao.addClassName("vazio-nota");
        Paragraph recusa = Formatos.aviso();
        dialog.add(new Campo("Nome", nome), new Campo("Capacidade", capacidade), explicacao, recusa);
        dialog.getFooter().add(Acao.claro("Cancelar", dialog::close), Acao.primario("Salvar estação", () -> {
            try {
                int itens = Formatos.lerInteiro(capacidade.getValue());
                EstacaoResumo salva = existente == null
                        ? servico.cadastrar(UnidadeDeDemonstracao.ID, nome.getValue(), itens)
                        : servico.editar(existente.id(), nome.getValue(), itens);
                dialog.close();
                Formatos.mostrarSucesso(aviso, "Estação " + salva.nome() + (existente == null ? " cadastrada." : " salva."));
                render();
            } catch (RegraDeNegocioException erro) {
                Formatos.mostrarErro(recusa, erro.getMessage());
            }
        }));
        dialog.open();
    }

    private void confirmarDesativacao(EstacaoResumo estacao, Map<String, String> produtos) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Desativar a estação " + estacao.nome() + "?");
        String doCardapio = produtos.getOrDefault(estacao.id(), "");
        dialog.add(new Paragraph("Inativa, ela não recebe produtos novos"
                + (doCardapio.isEmpty() ? "" : ", e pedidos com " + doCardapio + " não são criados até a reativação")
                + ". O histórico dos pedidos continua registrando a estação."));
        dialog.getFooter().add(Acao.claro("Cancelar", dialog::close), Acao.perigo("Desativar estação", () -> {
            dialog.close();
            try {
                servico.desativar(estacao.id());
                Formatos.mostrarSucesso(aviso, "Estação " + estacao.nome() + " desativada.");
            } catch (RegraDeNegocioException erro) {
                Formatos.mostrarErro(aviso, "A " + estacao.nome() + " não foi desativada: " + erro.getMessage() + ".");
            }
            render();
        }));
        dialog.open();
    }

    private void reativar(EstacaoResumo estacao) {
        try {
            servico.reativar(estacao.id());
            Formatos.mostrarSucesso(aviso, "Estação " + estacao.nome() + " reativada.");
        } catch (RegraDeNegocioException erro) {
            Formatos.mostrarErro(aviso, erro.getMessage());
        }
        render();
    }
}
