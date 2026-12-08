package br.edu.cesar.filafood.apresentacao.preparo;

import java.util.List;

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
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;

/** Tela Preparo dos produtos (F11 RN 2): estação e tempo de preparo unitário de cada produto na unidade. */
@Route(value = "preparo-dos-produtos", layout = MainLayout.class)
@PageTitle("FilaFood · Preparo dos produtos")
public class PreparoDosProdutosRota extends Div {

    private final ConfiguracaoServicoAplicacao servico;
    private final EstacaoServicoAplicacao estacoes;
    private final Cabecalho cabecalho = new Cabecalho("Preparo dos produtos", "Estação e tempo de preparo unitário de "
            + "cada produto na unidade " + UnidadeDeDemonstracao.NOME + ".");
    private final Div lista = new Div();
    private final Paragraph aviso = Formatos.aviso();

    public PreparoDosProdutosRota(ConfiguracaoServicoAplicacao servico, EstacaoServicoAplicacao estacoes) {
        this.servico = servico;
        this.estacoes = estacoes;
        add(cabecalho, aviso, lista, Formatos.rodape("Em cada unidade, o produto tem uma única estação e um tempo de "
                + "preparo unitário maior que zero. Produto sem configuração não pode ser vendido. A mudança vale para "
                + "os pedidos criados depois dela: o item guarda o tempo do momento do envio."));
        render();
    }

    private void render() {
        List<ProdutoDoPreparo> produtos = servico.listar(UnidadeDeDemonstracao.ID);
        long comAviso = produtos.stream()
                .filter(produto -> produto.situacao() != ProdutoDoPreparo.Situacao.PODE_SER_VENDIDO).count();
        cabecalho.badges(Badge.neutro(produtos.size() + (produtos.size() == 1 ? " produto" : " produtos")),
                comAviso == 0 ? Badge.ok("todos podem ser vendidos") : Badge.repor(comAviso + " com aviso"));
        lista.removeAll();
        if (produtos.isEmpty()) {
            Paragraph vazio = new Paragraph("Nenhum produto no cardápio da unidade.");
            vazio.addClassName("vazio-nota");
            lista.add(vazio);
            return;
        }
        Tabela tabela = new Tabela("Produto", "Estação", "Tempo de preparo", "Situação", "Ações");
        for (ProdutoDoPreparo produto : produtos) {
            Span nome = new Span(produto.nome());
            nome.addClassName("destaque");
            Div acoes = new Div(Acao.link(produto.estacaoId().isPresent() ? "Editar" : "Configurar",
                    () -> abrirFormulario(produto)));
            acoes.addClassName("acoes");
            tabela.linha(nome, new Span(produto.estacao().orElse("—")),
                    new Span(produto.tempoMinutos().map(tempo -> tempo + " min").orElse("—")), situacao(produto), acoes);
        }
        lista.add(tabela);
    }

    private void abrirFormulario(ProdutoDoPreparo produto) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Preparo · " + produto.nome());
        List<EstacaoResumo> daUnidade = estacoes.listar(UnidadeDeDemonstracao.ID);
        Select<EstacaoResumo> estacao = new Select<>();
        estacao.setAriaLabel("Estação");
        estacao.setPlaceholder("Selecione a estação");
        estacao.setItems(daUnidade);
        estacao.setItemLabelGenerator(opcao -> opcao.ativa() ? opcao.nome() : opcao.nome() + " (inativa)");
        produto.estacaoId().flatMap(id -> daUnidade.stream().filter(opcao -> opcao.id().equals(id)).findFirst())
                .ifPresent(estacao::setValue);
        Input tempo = Entradas.texto();
        tempo.setAriaLabel("Tempo de preparo (min)");
        tempo.getElement().setAttribute("inputmode", "numeric");
        produto.tempoMinutos().ifPresent(minutos -> tempo.setValue(String.valueOf(minutos)));
        Paragraph nota = new Paragraph("Os pedidos já enviados guardam o tempo do momento do envio; o prazo prometido "
                + "deles não é recalculado.");
        nota.addClassName("vazio-nota");
        Paragraph recusa = Formatos.aviso();
        dialog.add(new Campo("Estação", estacao), new Campo("Tempo de preparo (min)", tempo), nota, recusa);
        dialog.getFooter().add(Acao.claro("Cancelar", dialog::close), Acao.primario("Salvar", () -> {
            try {
                // Sem estação escolhida, o domínio recusa com "escolha a estação do produto".
                servico.definir(UnidadeDeDemonstracao.ID, produto.produtoId(),
                        estacao.getValue() == null ? "" : estacao.getValue().id(), Formatos.lerInteiro(tempo.getValue()));
                dialog.close();
                Formatos.mostrarSucesso(aviso, "Preparo do " + produto.nome() + " salvo: " + estacao.getValue().nome()
                        + ", " + tempo.getValue().strip() + " min.");
                render();
            } catch (RegraDeNegocioException erro) {
                Formatos.mostrarErro(recusa, erro.getMessage());
            }
        }));
        dialog.open();
    }

    private static Span situacao(ProdutoDoPreparo produto) {
        String rotulo = produto.situacao().rotulo();
        return switch (produto.situacao()) {
            case PODE_SER_VENDIDO -> Badge.ok(rotulo);
            case ESTACAO_INATIVA -> Badge.alerta(rotulo);
            case SEM_CONFIGURACAO, SEM_FICHA_TECNICA -> Badge.repor(rotulo);
        };
    }
}
