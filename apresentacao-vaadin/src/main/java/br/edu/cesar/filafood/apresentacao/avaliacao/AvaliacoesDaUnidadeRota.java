package br.edu.cesar.filafood.apresentacao.avaliacao;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.avaliacao.AvaliacaoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.avaliacao.AvaliacoesDaUnidade;
import br.edu.cesar.filafood.aplicacao.avaliacao.ProdutoAvaliado;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.cupom.Formatos;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.avaliacao.AvaliacaoPublica;
import br.edu.cesar.filafood.dominio.avaliacao.RegraDeNegocioException;

/**
 * Avaliações da unidade para o gestor (F12 RN 4 e RN 5): média, distribuição das notas e comentários,
 * com filtro por produto. As avaliações são anônimas: não mostram o cliente nem o pedido.
 */
@Route(value = "avaliacoes", layout = MainLayout.class)
@PageTitle("FilaFood · Avaliações")
public class AvaliacoesDaUnidadeRota extends Div {

    private static final String TODOS = "Todos os produtos";

    private final AvaliacaoServicoAplicacao servico;
    private final Cabecalho cabecalho = new Cabecalho("Avaliações", "O que os clientes de "
            + UnidadeDeDemonstracao.NOME + " acharam dos pedidos concluídos.");
    private final Select<String> produto = new Select<>();
    private final Div conteudo = new Div();
    private final Paragraph aviso = Formatos.aviso();
    private final Map<String, String> idPorNome;

    public AvaliacoesDaUnidadeRota(AvaliacaoServicoAplicacao servico) {
        this.servico = servico;
        List<ProdutoAvaliado> produtos = servico.produtosAvaliados(UnidadeDeDemonstracao.ID);
        idPorNome = produtos.stream().collect(Collectors.toMap(ProdutoAvaliado::nome, ProdutoAvaliado::id,
                (primeiro, segundo) -> primeiro, java.util.LinkedHashMap::new));
        produto.setAriaLabel("Filtro por produto");
        produto.setItems(java.util.stream.Stream.concat(java.util.stream.Stream.of(TODOS),
                idPorNome.keySet().stream()).toList());
        produto.setValue(TODOS);
        produto.addClassName("filtro");
        produto.addValueChangeListener(evento -> render());
        Div barra = new Div(produto);
        barra.addClassName("barra");
        add(cabecalho, aviso, barra, conteudo);
        render();
    }

    private void render() {
        conteudo.removeAll();
        String filtro = produto.getValue() == null ? TODOS : produto.getValue();
        try {
            AvaliacoesDaUnidade dados = servico.consultar(UnidadeDeDemonstracao.ID,
                    TODOS.equals(filtro) ? null : idPorNome.get(filtro));
            var resumo = dados.resumo();
            cabecalho.badges(Badge.neutro(resumo.total() + (resumo.total() == 1 ? " avaliação" : " avaliações")),
                    Badge.ok(resumo.media() == null ? "sem nota" : "média " + resumo.media().toPlainString()));
            if (resumo.total() == 0) {
                Paragraph vazio = new Paragraph("Nenhuma avaliação para o filtro escolhido.");
                vazio.addClassName("vazio-nota");
                conteudo.add(vazio);
                return;
            }
            conteudo.add(Formatos.kpis(
                    Formatos.kpi("Média", resumo.media().toPlainString(), "de 1 a 5"),
                    Formatos.kpi("Avaliações", String.valueOf(resumo.total()), "no filtro"),
                    Formatos.kpi("Com comentário", String.valueOf(resumo.comComentario()), "escritos pelo cliente")),
                    distribuicao(resumo.distribuicao(), resumo.total()), comentarios(resumo.avaliacoes(),
                            dados.nomesDosProdutos()));
        } catch (RegraDeNegocioException recusa) {
            Formatos.mostrarErro(aviso, recusa.getMessage());
        }
    }

    private static Div distribuicao(Map<Integer, Integer> notas, int total) {
        Tabela tabela = new Tabela("Nota", "Avaliações", "Participação");
        for (int nota = 5; nota >= 1; nota--) {
            int quantidade = notas.getOrDefault(nota, 0);
            BigDecimal parte = BigDecimal.valueOf(quantidade * 100L).divide(BigDecimal.valueOf(total), 1,
                    java.math.RoundingMode.HALF_UP);
            tabela.linha(new Span(nota + (nota == 1 ? " estrela" : " estrelas")), new Span(String.valueOf(quantidade)),
                    new Span(parte.toPlainString().replace('.', ',') + "%"));
        }
        return new Div(Formatos.cartao("Distribuição das notas", tabela));
    }

    private static Div comentarios(List<AvaliacaoPublica> avaliacoes, Map<String, String> nomes) {
        Tabela tabela = new Tabela("Quando", "Nota", "Produtos", "Comentário");
        tabela.addClassName("tabela-rolavel");
        for (AvaliacaoPublica avaliacao : avaliacoes) {
            String produtos = avaliacao.produtos().stream().map(id -> nomes.getOrDefault(id, "produto removido"))
                    .collect(Collectors.joining(", "));
            tabela.linha(new Span(Formatos.diaEHora(avaliacao.registradaEm())), new Span(avaliacao.nota() + " de 5"),
                    new Span(produtos), new Span(avaliacao.comentario() == null ? "—" : avaliacao.comentario()));
        }
        return new Div(Formatos.cartao("Avaliações recentes", tabela));
    }
}
