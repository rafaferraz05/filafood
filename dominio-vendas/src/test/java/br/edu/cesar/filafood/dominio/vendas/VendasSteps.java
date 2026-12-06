package br.edu.cesar.filafood.dominio.vendas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Estado novo por cenário (picocontainer). Todos os efeitos passam pelo domínio de src/main. */
public class VendasSteps {

    private static final Map<String, DayOfWeek> DIAS = Map.of(
            "domingo", DayOfWeek.SUNDAY, "segunda", DayOfWeek.MONDAY, "terça", DayOfWeek.TUESDAY,
            "quarta", DayOfWeek.WEDNESDAY, "quinta", DayOfWeek.THURSDAY, "sexta", DayOfWeek.FRIDAY,
            "sábado", DayOfWeek.SATURDAY);

    private final DublesDeVendas.Pedidos pedidos = new DublesDeVendas.Pedidos();
    private final DublesDeVendas.Funcionarios funcionarios = new DublesDeVendas.Funcionarios();
    private final DublesDeVendas.Configuracoes configuracoes = new DublesDeVendas.Configuracoes();
    private final DublesDeVendas.Relatorios relatorios = new DublesDeVendas.Relatorios();
    private final DublesDeVendas.RelogioAjustavel relogio =
            new DublesDeVendas.RelogioAjustavel(Instant.parse("2026-12-05T15:00:00Z"));
    private final VendasServico servico =
            new VendasServico(pedidos, funcionarios, configuracoes, relatorios, relogio);
    private final AtomicInteger sequencia = new AtomicInteger();

    private String unidadePadrao;
    private String erro;
    private PainelDeVendas painel;
    private ConfiguracaoDoRelatorio configuracao;
    private List<RelatorioDeVendas> lista;
    private RelatorioDeVendas aberto;

    // ---------- Dado ----------

    @Dado("a unidade {string} com o gestor {string}, o atendente {string} e o cozinheiro {string}")
    public void unidadeCompleta(String unidade, String gestor, String atendente, String cozinheiro) {
        unidadePadrao = unidade;
        funcionarios.todos.put(gestor, new FuncionarioDaUnidade(gestor, unidade, Funcao.GESTOR, true));
        funcionarios.todos.put(atendente, new FuncionarioDaUnidade(atendente, unidade, Funcao.ATENDENTE, true));
        funcionarios.todos.put(cozinheiro, new FuncionarioDaUnidade(cozinheiro, unidade, Funcao.COZINHEIRO, true));
    }

    @Dado("a unidade {string} com o gestor {string}")
    public void outraUnidade(String unidade, String gestor) {
        funcionarios.todos.put(gestor, new FuncionarioDaUnidade(gestor, unidade, Funcao.GESTOR, true));
    }

    @Dado("o funcionário {string} está desativado")
    public void desativado(String funcionario) {
        var f = funcionarios.todos.get(funcionario);
        funcionarios.todos.put(funcionario, new FuncionarioDaUnidade(f.id(), f.unidadeId(), f.funcao(), false));
    }

    @Dado("um pedido concluído em {string} por {string} com desconto {string} e os itens {string}")
    public void pedido(String data, String modalidade, String desconto, String itens) {
        pedidoNaUnidade(data, unidadePadrao, modalidade, desconto, itens);
    }

    @Dado("um pedido concluído em {string} na unidade {string} por {string} com desconto {string} e os itens {string}")
    public void pedidoNaUnidade(String data, String unidade, String modalidade, String desconto, String itens) {
        var lista = new ArrayList<ItemVendido>();
        for (var texto : itens.split(";")) {
            var partes = texto.split(":");
            lista.add(new ItemVendido(partes[0], partes[0], Integer.parseInt(partes[1]), new BigDecimal(partes[2])));
        }
        pedidos.adicionar(unidade, new PedidoContado("p" + sequencia.incrementAndGet(), LocalDate.parse(data),
                Modalidade.valueOf(modalidade.toUpperCase()), new BigDecimal(desconto), lista));
    }

    @Dado("a unidade já tem {int} relatórios salvos")
    public void unidadeJaTem(int quantidade) {
        for (int i = 0; i < quantidade; i++) {
            relatorios.salvar(RelatorioDeVendas.reconstituir(RelatorioId.novo(), unidadePadrao, "marcos",
                    "Antigo " + i, new Periodo(LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-31")),
                    Modalidade.TODAS, Indicadores.de(List.of()), List.of(), relogio.instant()));
        }
    }

    @Dado("passa um minuto")
    public void passaUmMinuto() {
        relogio.avancarMinutos(1);
    }

    // ---------- Quando ----------

    @Quando("o gestor {string} gera o relatório de {string} a {string}")
    public void gerar(String gestor, String inicio, String fim) {
        tentar(() -> painel = servico.gerar(gestor, LocalDate.parse(inicio), LocalDate.parse(fim), null));
    }

    @Quando("o gestor {string} gera o relatório de {string} a {string} só de {string}")
    public void gerarComModalidade(String gestor, String inicio, String fim, String modalidade) {
        tentar(() -> painel = servico.gerar(gestor, LocalDate.parse(inicio), LocalDate.parse(fim),
                Modalidade.valueOf(modalidade.toUpperCase())));
    }

    @Quando("o gestor {string} consulta a configuração do relatório")
    public void consultarConfiguracao(String gestor) {
        tentar(() -> configuracao = servico.configuracao(gestor));
    }

    @Quando("o gestor {string} configura o ranking para {int} produtos")
    public void configurar(String gestor, int quantidade) {
        tentar(() -> configuracao = servico.configurar(gestor, quantidade));
        if (erro != null) {
            var recusa = erro;
            tentar(() -> configuracao = servico.configuracao(gestor));
            erro = recusa;
        }
    }

    @Quando("o gestor {string} salva o relatório {string} de {string} a {string}")
    public void salvar(String gestor, String nome, String inicio, String fim) {
        tentar(() -> servico.salvar(gestor, LocalDate.parse(inicio), LocalDate.parse(fim), null, nome));
    }

    @Quando("o gestor {string} lista os relatórios")
    public void listar(String gestor) {
        tentar(() -> lista = servico.listar(gestor));
    }

    @Quando("o gestor {string} abre o relatório {string}")
    public void abrir(String gestor, String nome) {
        tentar(() -> aberto = servico.abrir(gestor, idDoRelatorio(nome)));
    }

    @Quando("o gestor {string} exclui o relatório {string}")
    public void excluir(String gestor, String nome) {
        tentar(() -> servico.excluir(gestor, idDoRelatorio(nome)));
    }

    // ---------- Então ----------

    @Então("a operação termina sem recusa")
    public void semRecusa() {
        assertNull(erro, "recusa inesperada: " + erro);
    }

    @Então("a operação é recusada com {string}")
    public void recusada(String mensagem) {
        assertEquals(mensagem, erro);
    }

    @Então("a quantidade do ranking é {int}")
    public void quantidadeDoRanking(int esperada) {
        assertEquals(esperada, configuracao.quantidadeDoRanking());
    }

    @Então("os indicadores mostram {int} pedidos, receita líquida {string}, ticket médio {string}, {int} itens e descontos {string}")
    public void indicadores(int pedidos, String receita, String ticket, int itens, String descontos) {
        var i = painel.indicadores();
        assertEquals(pedidos, i.pedidos());
        assertEquals(receita, dinheiro(i.receitaLiquida()));
        assertEquals(ticket, i.ticketMedio() == null ? "sem vendas" : dinheiro(i.ticketMedio()));
        assertEquals(itens, i.itens());
        assertEquals(descontos, dinheiro(i.descontos()));
    }

    @Então("a receita bruta é {string} e a conferência fecha")
    public void conferencia(String bruta) {
        var i = painel.indicadores();
        assertEquals(bruta, dinheiro(i.receitaBruta()));
        assertEquals(i.receitaLiquida(), i.receitaBruta().subtract(i.descontos()));
    }

    @Então("o período anterior vai de {string} a {string}")
    public void periodoAnterior(String inicio, String fim) {
        var anterior = painel.comparacao().periodoAnterior();
        assertEquals(LocalDate.parse(inicio), anterior.inicio());
        assertEquals(LocalDate.parse(fim), anterior.fim());
    }

    @Então("a variação de pedidos é {string}")
    public void variacaoDePedidos(String esperada) {
        assertEquals(esperada, texto(painel.comparacao().pedidos()));
    }

    @Então("a variação da receita é {string}")
    public void variacaoDaReceita(String esperada) {
        assertEquals(esperada, texto(painel.comparacao().receitaLiquida()));
    }

    @Então("a variação do ticket médio é {string}")
    public void variacaoDoTicket(String esperada) {
        assertEquals(esperada, texto(painel.comparacao().ticketMedio()));
    }

    @Então("o ranking tem {int} produtos")
    public void tamanhoDoRanking(int esperado) {
        assertEquals(esperado, painel.ranking().size());
    }

    @Então("o produto {int} do ranking é {string} com receita {string} e participação {string}")
    public void itemDoRanking(int posicao, String produto, String receita, String participacao) {
        var item = painel.ranking().get(posicao - 1);
        assertEquals(posicao, item.posicao());
        assertEquals(produto, item.produto());
        assertEquals(receita, dinheiro(item.receitaBruta()));
        assertEquals(participacao, dinheiro(item.participacao()).replace(".", "") + "%");
    }

    @Então("a média de {string} é {string} em {int} ocorrências")
    public void mediaDoDia(String dia, String media, int ocorrencias) {
        var linha = painel.porDiaDaSemana().dias().stream()
                .filter(d -> d.dia() == DIAS.get(dia)).findFirst().orElseThrow();
        assertEquals(media, dinheiro(linha.media()));
        assertEquals(ocorrencias, linha.ocorrencias());
    }

    @Então("o melhor dia é {string}")
    public void melhorDia(String dia) {
        assertEquals(DIAS.get(dia), painel.porDiaDaSemana().melhorDia());
    }

    @Então("não há melhor dia")
    public void semMelhorDia() {
        assertNull(painel.porDiaDaSemana().melhorDia());
    }

    @Então("a unidade tem {int} relatórios salvos")
    public void quantidadeSalva(int esperada) {
        assertEquals(esperada, relatorios.daUnidade(unidadePadrao).size());
    }

    @Então("o relatório salvo {string} guarda {int} pedidos e receita líquida {string}")
    public void relatorioGuarda(String nome, int pedidos, String receita) {
        var r = relatorios.porId(idDoRelatorio(nome)).orElseThrow();
        assertEquals(pedidos, r.getIndicadores().pedidos());
        assertEquals(receita, dinheiro(r.getIndicadores().receitaLiquida()));
    }

    @Então("o relatório salvo {string} guarda o ranking com {int} produtos")
    public void relatorioGuardaRanking(String nome, int produtos) {
        assertEquals(produtos, relatorios.porId(idDoRelatorio(nome)).orElseThrow().getRanking().size());
    }

    @Então("o relatório aberto mostra {int} pedidos e receita líquida {string}")
    public void relatorioAberto(int pedidos, String receita) {
        assertNotNull(aberto);
        assertEquals(pedidos, aberto.getIndicadores().pedidos());
        assertEquals(receita, dinheiro(aberto.getIndicadores().receitaLiquida()));
    }

    @Então("a lista mostra {string} antes de {string}")
    public void ordemDaLista(String primeiro, String segundo) {
        var nomes = lista.stream().map(RelatorioDeVendas::getNome).toList();
        assertEquals(true, nomes.indexOf(primeiro) < nomes.indexOf(segundo));
    }

    @Então("a lista tem {int} relatórios")
    public void tamanhoDaLista(int esperado) {
        assertEquals(esperado, lista.size());
    }

    @Então("a unidade continua com {int} pedidos concluídos")
    public void pedidosContinuam(int esperado) {
        assertEquals(esperado, pedidos.total(unidadePadrao));
    }

    // ---------- apoio ----------

    private RelatorioId idDoRelatorio(String nome) {
        return relatorios.guardados.stream().filter(r -> r.getNome().equalsIgnoreCase(nome))
                .map(RelatorioDeVendas::getId).findFirst().orElse(RelatorioId.novo());
    }

    private static String dinheiro(BigDecimal valor) {
        return valor.toPlainString().replace('.', ',');
    }

    private static String texto(Variacao v) {
        if (v.semBase()) {
            return "sem base de comparação";
        }
        return (v.percentual().signum() >= 0 ? "+" : "") + dinheiro(v.percentual()) + "%";
    }

    private void tentar(Runnable acao) {
        erro = null;
        try {
            acao.run();
        } catch (RegraDeNegocioException e) {
            erro = e.getMessage();
        }
    }
}
