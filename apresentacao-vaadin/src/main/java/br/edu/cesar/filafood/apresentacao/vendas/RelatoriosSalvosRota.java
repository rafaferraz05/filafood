package br.edu.cesar.filafood.apresentacao.vendas;

import java.util.List;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.vendas.VendasServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.config.FuncionariosDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.cupom.Formatos;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.vendas.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.vendas.RelatorioDeVendas;

/**
 * Relatórios de vendas salvos da unidade (F13 RN 6 e RN 7): abrir mostra os números gravados na
 * hora de salvar, sem refazer a conta; excluir apaga só o relatório.
 */
@Route(value = "relatorios-de-vendas", layout = MainLayout.class)
@PageTitle("FilaFood · Relatórios de vendas")
public class RelatoriosSalvosRota extends Div {

    private final VendasServicoAplicacao servico;
    private final Cabecalho cabecalho = new Cabecalho("Relatórios de vendas", "Relatórios salvos de "
            + UnidadeDeDemonstracao.NOME + ", do mais recente para o mais antigo.");
    private final Div lista = new Div();
    private final Div aberto = new Div();
    private final Paragraph aviso = Formatos.aviso();

    public RelatoriosSalvosRota(VendasServicoAplicacao servico) {
        this.servico = servico;
        add(cabecalho, aviso, lista, aberto);
        render();
    }

    private void render() {
        lista.removeAll();
        try {
            List<RelatorioDeVendas> relatorios = servico.listar(FuncionariosDeDemonstracao.GESTOR_ID);
            cabecalho.badges(Badge.neutro(relatorios.size() + (relatorios.size() == 1 ? " relatório" : " relatórios")));
            if (relatorios.isEmpty()) {
                Paragraph vazio = new Paragraph("Nenhum relatório salvo. Gere um painel e use Salvar relatório.");
                vazio.addClassName("vazio-nota");
                lista.add(vazio);
                return;
            }
            Tabela tabela = new Tabela("Nome", "Período", "Modalidade", "Pedidos", "Receita líquida", "Salvo em",
                    "Ações");
            tabela.addClassName("tabela-rolavel");
            for (RelatorioDeVendas relatorio : relatorios) {
                Div acoes = new Div(Acao.link("Abrir", () -> abrir(relatorio)),
                        Acao.apagada("Excluir", () -> confirmarExclusao(relatorio)));
                acoes.addClassName("acoes");
                tabela.linha(new Span(relatorio.getNome()),
                        new Span(Formatos.data(relatorio.getPeriodo().inicio()) + " a "
                                + Formatos.data(relatorio.getPeriodo().fim())),
                        new Span(Vitrine.modalidade(relatorio.getModalidade())),
                        new Span(String.valueOf(relatorio.getIndicadores().pedidos())),
                        new Span(Formatos.dinheiro(relatorio.getIndicadores().receitaLiquida())),
                        new Span(Formatos.diaEHora(relatorio.getSalvoEm())), acoes);
            }
            lista.add(tabela);
        } catch (RegraDeNegocioException recusa) {
            Formatos.mostrarErro(aviso, recusa.getMessage());
        }
    }

    private void abrir(RelatorioDeVendas escolhido) {
        aberto.removeAll();
        try {
            RelatorioDeVendas relatorio = servico.abrir(FuncionariosDeDemonstracao.GESTOR_ID, escolhido.getId());
            aberto.add(Formatos.cartaoComNota(relatorio.getNome(),
                    "salvo em " + Formatos.diaEHora(relatorio.getSalvoEm()),
                    Vitrine.indicadores(relatorio.getIndicadores()), Vitrine.ranking(relatorio.getRanking()),
                    Formatos.rodape("Números gravados na hora de salvar: não mudam se novos pedidos forem concluídos.")));
        } catch (RegraDeNegocioException recusa) {
            Formatos.mostrarErro(aviso, recusa.getMessage());
        }
    }

    private void confirmarExclusao(RelatorioDeVendas relatorio) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Excluir o relatório " + relatorio.getNome());
        dialog.add(new Paragraph("Só o relatório salvo é apagado. Pedidos e produtos não são afetados."));
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Excluir relatório", () -> {
            try {
                servico.excluir(FuncionariosDeDemonstracao.GESTOR_ID, relatorio.getId());
                dialog.close();
                aberto.removeAll();
                Formatos.mostrarSucesso(aviso, "Relatório excluído.");
                render();
            } catch (RegraDeNegocioException erro) {
                dialog.close();
                Formatos.mostrarErro(aviso, erro.getMessage());
            }
        }));
        dialog.open();
    }
}
