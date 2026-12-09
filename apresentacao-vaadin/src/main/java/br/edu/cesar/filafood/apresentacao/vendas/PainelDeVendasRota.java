package br.edu.cesar.filafood.apresentacao.vendas;

import java.time.LocalDate;
import java.time.ZoneId;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.vendas.VendasServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.config.FuncionariosDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.cupom.Formatos;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.vendas.Comparacao;
import br.edu.cesar.filafood.dominio.vendas.MediaDoDia;
import br.edu.cesar.filafood.dominio.vendas.Modalidade;
import br.edu.cesar.filafood.dominio.vendas.PainelDeVendas;
import br.edu.cesar.filafood.dominio.vendas.RegraDeNegocioException;

/**
 * Painel de vendas do gestor (F13 RN 1 a 6): indicadores, comparação com o período anterior, ranking
 * de produtos e média por dia da semana, com a opção de salvar o relatório. O gestor da demonstração
 * é a Marina (seed V917).
 */
@Route(value = "painel-de-vendas", layout = MainLayout.class)
@PageTitle("FilaFood · Painel de vendas")
public class PainelDeVendasRota extends Div {

    private static final String[] MODALIDADES = { "Todas", "Entrega", "Retirada" };

    private final VendasServicoAplicacao servico;
    private final Cabecalho cabecalho = new Cabecalho("Painel de vendas", "Vendas concluídas de "
            + UnidadeDeDemonstracao.NOME + " por período e modalidade.");
    private final Input inicio = Entradas.texto();
    private final Input fim = Entradas.texto();
    private final Select<String> modalidade = new Select<>();
    private final Input quantidade = Entradas.texto();
    private final Div painel = new Div();
    private final Paragraph aviso = Formatos.aviso();
    private final Div acoesDoPainel = new Div();

    public PainelDeVendasRota(VendasServicoAplicacao servico) {
        this.servico = servico;
        LocalDate hoje = LocalDate.now(ZoneId.of("America/Recife"));
        inicio.setValue(Formatos.data(hoje.minusDays(29)));
        fim.setValue(Formatos.data(hoje));
        inicio.setAriaLabel("Data inicial");
        fim.setAriaLabel("Data final");
        modalidade.setAriaLabel("Modalidade");
        modalidade.setItems(MODALIDADES);
        modalidade.setValue("Todas");
        modalidade.addClassName("filtro");
        Div filtros = new Div(new Campo("De (dd/mm/aaaa)", inicio), new Campo("Até (dd/mm/aaaa)", fim),
                new Campo("Modalidade", modalidade), Acao.primario("Gerar painel", this::gerar));
        filtros.addClassName("barra");

        quantidade.setAriaLabel("Produtos no ranking");
        quantidade.setValue(String.valueOf(lerConfiguracao()));
        Div ranking = new Div(new Campo("Produtos no ranking (1 a 50)", quantidade),
                Acao.claro("Salvar configuração", this::configurar));
        ranking.addClassName("barra");

        acoesDoPainel.addClassName("acoes-form");
        add(cabecalho, aviso, filtros, ranking, painel, acoesDoPainel);
        gerar();
    }

    private int lerConfiguracao() {
        try {
            return servico.configuracao(FuncionariosDeDemonstracao.GESTOR_ID).quantidadeDoRanking();
        } catch (RegraDeNegocioException recusa) {
            Formatos.mostrarErro(aviso, recusa.getMessage());
            return 10;
        }
    }

    private void configurar() {
        try {
            var configuracao = servico.configurar(FuncionariosDeDemonstracao.GESTOR_ID,
                    Formatos.lerInteiro(quantidade.getValue()));
            Formatos.mostrarSucesso(aviso, "O ranking agora mostra " + configuracao.quantidadeDoRanking()
                    + " produtos.");
            gerar();
        } catch (RegraDeNegocioException recusa) {
            Formatos.mostrarErro(aviso, recusa.getMessage());
        }
    }

    private Modalidade modalidadeEscolhida() {
        return Vitrine.modalidade(modalidade.getValue());
    }

    private void gerar() {
        painel.removeAll();
        acoesDoPainel.removeAll();
        try {
            PainelDeVendas dados = servico.gerar(FuncionariosDeDemonstracao.GESTOR_ID,
                    Formatos.lerData(inicio.getValue()), Formatos.lerData(fim.getValue()), modalidadeEscolhida());
            aviso.setVisible(false);
            cabecalho.badges(Badge.neutro(Formatos.data(dados.periodo().inicio()) + " a "
                    + Formatos.data(dados.periodo().fim())), Badge.ok(Vitrine.modalidade(dados.modalidade())));
            painel.add(Vitrine.indicadores(dados.indicadores()), comparacao(dados.comparacao()));
            if (dados.indicadores().pedidos() == 0) {
                Paragraph vazio = new Paragraph("Nenhum pedido concluído no período. Relatório sem pedidos não "
                        + "pode ser salvo.");
                vazio.addClassName("vazio-nota");
                painel.add(vazio);
                return;
            }
            painel.add(Vitrine.ranking(dados.ranking()), diasDaSemana(dados));
            acoesDoPainel.add(Acao.primario("Salvar relatório", this::pedirNome));
        } catch (RegraDeNegocioException recusa) {
            Formatos.mostrarErro(aviso, recusa.getMessage());
        }
    }

    private static Div comparacao(Comparacao comparacao) {
        Tabela tabela = new Tabela("Indicador", "Período", "Período anterior", "Variação");
        tabela.linha(new Span("Pedidos"), new Span(String.valueOf(comparacao.atual().pedidos())),
                new Span(String.valueOf(comparacao.anterior().pedidos())),
                new Span(Vitrine.variacao(comparacao.pedidos())));
        tabela.linha(new Span("Receita líquida"), new Span(Formatos.dinheiro(comparacao.atual().receitaLiquida())),
                new Span(Formatos.dinheiro(comparacao.anterior().receitaLiquida())),
                new Span(Vitrine.variacao(comparacao.receitaLiquida())));
        tabela.linha(new Span("Ticket médio"), new Span(Vitrine.ticket(comparacao.atual().ticketMedio())),
                new Span(Vitrine.ticket(comparacao.anterior().ticketMedio())),
                new Span(Vitrine.variacao(comparacao.ticketMedio())));
        return new Div(Formatos.cartaoComNota("Comparação com o período anterior",
                Formatos.data(comparacao.periodoAnterior().inicio()) + " a "
                        + Formatos.data(comparacao.periodoAnterior().fim()), tabela));
    }

    private static Div diasDaSemana(PainelDeVendas dados) {
        Tabela tabela = new Tabela("Dia da semana", "Ocorrências", "Receita líquida", "Média por dia");
        for (MediaDoDia dia : dados.porDiaDaSemana().dias()) {
            Span nome = new Span(Vitrine.dia(dia.dia()));
            tabela.linha(nome, new Span(String.valueOf(dia.ocorrencias())),
                    new Span(Formatos.dinheiro(dia.receitaLiquida())), new Span(Formatos.dinheiro(dia.media())));
        }
        var melhor = dados.porDiaDaSemana().melhorDia();
        return new Div(Formatos.cartaoComNota("Vendas por dia da semana",
                melhor == null ? "sem dia em destaque" : "melhor dia: " + Vitrine.dia(melhor), tabela));
    }

    private void pedirNome() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Salvar relatório");
        Input nome = Entradas.texto();
        nome.setAriaLabel("Nome do relatório");
        nome.setPlaceholder("Ex.: Novembro — todas as modalidades");
        Paragraph recusa = Formatos.aviso();
        dialog.add(new Paragraph("O relatório guarda os números como estão agora, com um nome único na unidade."),
                new Campo("Nome do relatório", nome), recusa);
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.primario("Salvar relatório", () -> {
            try {
                var salvo = servico.salvar(FuncionariosDeDemonstracao.GESTOR_ID, Formatos.lerData(inicio.getValue()),
                        Formatos.lerData(fim.getValue()), modalidadeEscolhida(), nome.getValue());
                dialog.close();
                Formatos.mostrarSucesso(aviso, "Relatório “" + salvo.getNome() + "” salvo. Veja em Relatórios salvos.");
            } catch (RegraDeNegocioException erro) {
                Formatos.mostrarErro(recusa, erro.getMessage());
            }
        }));
        dialog.open();
    }
}
