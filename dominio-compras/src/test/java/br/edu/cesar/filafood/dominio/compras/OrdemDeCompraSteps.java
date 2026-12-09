package br.edu.cesar.filafood.dominio.compras;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import br.edu.cesar.filafood.dominio.compras.suporte.MundoDasCompras;
import io.cucumber.java.Before;
import io.cucumber.java.pt.*;

/** Passos da F7 RN 5 (ordem de compra e estados) e RN 6 (recebimento e entrada no estoque). */
public class OrdemDeCompraSteps {

    private static final String UNIDADE = "00000000-0000-0000-0000-000000000001";

    private final MundoDasCompras mundo;
    private Instant relogio = Instant.parse("2026-12-08T10:00:00Z");

    public OrdemDeCompraSteps(MundoDasCompras mundo) {
        this.mundo = mundo;
    }

    @Before
    public void limpar() {
        mundo.ordem = null;
        mundo.entradas.clear();
    }

    @Dado("o insumo {string} fica {string} no estoque")
    public void insumoMudaDeEstado(String nome, String estado) {
        MundoDasCompras.InsumoDoEstoque atual = mundo.insumo(nome);
        mundo.insumos.put(nome, new MundoDasCompras.InsumoDoEstoque(atual.id(), estado.equals("ativo")));
    }

    @Dado("o gestor cria uma ordem de compra com {int} de {string}")
    public void criarComUmItem(int quantidade, String insumo) {
        criar(List.of(solicitado(insumo, quantidade)));
    }

    @Dado("o gestor cria uma ordem de compra com {int} de {string} e {int} de {string}")
    public void criarComDoisItens(int quantidade1, String insumo1, int quantidade2, String insumo2) {
        criar(List.of(solicitado(insumo1, quantidade1), solicitado(insumo2, quantidade2)));
    }

    @Quando("o gestor cria uma ordem de compra sem itens")
    public void criarSemItens() {
        criar(List.of());
    }

    @Quando("o gestor altera a quantidade de {string} na ordem para {int}")
    public void alterarQuantidade(String insumo, int quantidade) {
        ItemDaOrdem item = itemDe(insumo);
        mundo.tentar(() -> mundo.ordem.alterarQuantidade(mundo.fornecedor, item.id(), BigDecimal.valueOf(quantidade)));
    }

    @Dado("o gestor envia a ordem")
    public void enviar() {
        mundo.tentar(() -> mundo.ordem.enviar(agora()));
    }

    @Dado("o gestor cancela a ordem")
    public void cancelar() {
        mundo.tentar(() -> mundo.ordem.cancelar(agora()));
    }

    @Dado("o gestor recebe {int} de {string}")
    public void receber(int quantidade, String insumo) {
        ItemDaOrdem item = itemDe(insumo);
        boolean ativo = mundo.insumo(insumo).ativo();
        mundo.tentar(() -> mundo.entradas.add(
                mundo.ordem.receber(item.id(), BigDecimal.valueOf(quantidade), ativo, agora())));
    }

    @Então("a ordem fica {string}")
    public void estado(String estado) {
        assertEquals(EstadoDaOrdem.porRotulo(estado), mundo.ordem.estado());
    }

    @Então("nenhuma ordem é criada")
    public void nenhumaOrdem() {
        assertNull(mundo.ordem);
    }

    @Então("o item de {string} na ordem tem quantidade {int} e preço {double}")
    public void conferirItem(String insumo, int quantidade, double preco) {
        ItemDaOrdem item = itemDe(insumo);
        assertEquals(0, BigDecimal.valueOf(quantidade).compareTo(item.quantidade()));
        assertEquals(0, BigDecimal.valueOf(preco).compareTo(item.precoUnitario()));
    }

    @Então("o valor total da ordem é {double}")
    public void valorTotal(double valor) {
        assertEquals(0, BigDecimal.valueOf(valor).compareTo(mundo.ordem.valorTotal()));
    }

    @Então("o item de {string} na ordem tem {int} pendentes")
    public void pendentes(String insumo, int pendentes) {
        assertEquals(0, BigDecimal.valueOf(pendentes).compareTo(itemDe(insumo).pendente()));
    }

    @Então("a ordem registra as transições {string} com data e hora")
    public void transicoes(String esperadas) {
        List<EstadoDaOrdem> estados = Arrays.stream(esperadas.split(","))
                .map(String::strip)
                .map(EstadoDaOrdem::porRotulo)
                .toList();
        List<TransicaoDaOrdem> transicoes = mundo.ordem.transicoes();
        assertEquals(estados, transicoes.stream().map(TransicaoDaOrdem::estado).toList());
        assertTrue(transicoes.stream().allMatch(t -> t.em() != null));
    }

    @Então("o estoque recebe a entrada por compra de {int} de {string} ao custo {double}")
    public void entrada(int quantidade, String insumo, double custo) {
        RecebimentoDoItem ultima = mundo.entradas.get(mundo.entradas.size() - 1);
        assertEquals(mundo.insumo(insumo).id(), ultima.insumoId());
        assertEquals(0, BigDecimal.valueOf(quantidade).compareTo(ultima.quantidade()));
        assertEquals(0, BigDecimal.valueOf(custo).compareTo(ultima.custoUnitario()));
    }

    @Então("o estoque recebe {int} entrada(s) por compra")
    public void quantidadeDeEntradas(int quantidade) {
        assertEquals(quantidade, mundo.entradas.size());
        assertEquals(quantidade, mundo.ordem.recebimentos().size());
    }

    @Então("o estoque não recebe entrada por compra")
    public void semEntrada() {
        quantidadeDeEntradas(0);
    }

    private void criar(List<OrdemDeCompra.ItemSolicitado> itens) {
        mundo.tentar(() -> mundo.ordem = OrdemDeCompra.criar(OrdemDeCompraId.nova(), UNIDADE, mundo.fornecedor,
                new ArrayList<>(itens), agora()));
    }

    private OrdemDeCompra.ItemSolicitado solicitado(String insumo, int quantidade) {
        MundoDasCompras.InsumoDoEstoque doEstoque = mundo.insumo(insumo);
        return new OrdemDeCompra.ItemSolicitado(doEstoque.id(), doEstoque.ativo(), BigDecimal.valueOf(quantidade));
    }

    private ItemDaOrdem itemDe(String insumo) {
        return mundo.ordem.itemDoInsumo(mundo.insumo(insumo).id())
                .orElseThrow(() -> new AssertionError("a ordem não tem item de " + insumo));
    }

    /** Relógio que avança um minuto por transição, para as datas serem distintas. */
    private Instant agora() {
        relogio = relogio.plusSeconds(60);
        return relogio;
    }
}
