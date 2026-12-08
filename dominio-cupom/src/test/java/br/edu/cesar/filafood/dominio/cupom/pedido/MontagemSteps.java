package br.edu.cesar.filafood.dominio.cupom.pedido;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.edu.cesar.filafood.dominio.cupom.suporte.MundoDoCupom;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos da montagem do pedido (F10 RN 2). */
public class MontagemSteps {

    private final MundoDoCupom mundo;
    private String unidade;

    public MontagemSteps(MundoDoCupom mundo) {
        this.mundo = mundo;
    }

    @Dado("o cardápio da unidade {string}:")
    public void cardapioDaUnidade(String nomeDaUnidade, List<Map<String, String>> linhas) {
        unidade = MundoDoCupom.unidade(nomeDaUnidade);
        for (Map<String, String> linha : linhas) {
            String nome = linha.get("produto").strip();
            mundo.cardapio.put(nome, new ProdutoParaVenda(idDoProduto(nome), nome, true,
                    "sim".equals(linha.get("ficha técnica").strip()), "sim".equals(linha.get("preparo").strip()),
                    MundoDoCupom.dinheiro(linha.get("preço"))));
        }
    }

    @Quando("a cliente {string} monta um pedido de entrega na unidade {string}, com endereço atendido por zona:")
    public void entregaAtendida(String cliente, String nomeDaUnidade, List<Map<String, String>> itens) {
        montar(cliente, nomeDaUnidade, Modalidade.ENTREGA, itens, true);
    }

    @Dado("a cliente {string} montou um pedido de entrega na unidade {string}, com endereço atendido por zona:")
    public void montouEntregaAtendida(String cliente, String nomeDaUnidade, List<Map<String, String>> itens) {
        entregaAtendida(cliente, nomeDaUnidade, itens);
        mundo.semRecusa();
    }

    @Quando("a cliente {string} monta um pedido de entrega na unidade {string}, com endereço fora das zonas:")
    public void entregaForaDasZonas(String cliente, String nomeDaUnidade, List<Map<String, String>> itens) {
        montar(cliente, nomeDaUnidade, Modalidade.ENTREGA, itens, false);
    }

    @Quando("a cliente {string} monta um pedido de retirada na unidade {string}:")
    public void retirada(String cliente, String nomeDaUnidade, List<Map<String, String>> itens) {
        montar(cliente, nomeDaUnidade, Modalidade.RETIRADA, itens, false);
    }

    @Quando("a cliente {string} monta um pedido de entrega na unidade {string} sem itens")
    public void semItens(String cliente, String nomeDaUnidade) {
        montar(cliente, nomeDaUnidade, Modalidade.ENTREGA, List.of(), true);
    }

    @Quando("o preço do {string} muda para {double} no cardápio")
    public void precoMuda(String produto, double preco) {
        ProdutoParaVenda atual = mundo.cardapio.get(produto);
        mundo.cardapio.put(produto, new ProdutoParaVenda(atual.produtoId(), atual.nome(), atual.ativoNaUnidade(),
                atual.comFichaTecnica(), atual.comConfiguracaoDePreparo(), MundoDoCupom.dinheiro(preco)));
    }

    @Então("o pedido é montado com subtotal {double}")
    public void montadoComSubtotal(double subtotal) {
        mundo.semRecusa();
        assertNotNull(mundo.montado, "esperava o pedido montado");
        assertEquals(0, MundoDoCupom.dinheiro(subtotal).compareTo(mundo.montado.subtotal()));
    }

    @Então("o pedido é montado com {int} itens e subtotal {double}")
    public void montadoComItens(int itens, double subtotal) {
        montadoComSubtotal(subtotal);
        assertEquals(itens, mundo.montado.itens().size());
    }

    @Então("o item {string} continua com o preço {double}")
    public void itemContinuaComPreco(String produto, double preco) {
        itemGravaPreco(produto, preco);
    }

    @Então("o item {string} grava o preço {double}")
    public void itemGravaPreco(String produto, double preco) {
        ItemComPreco item = mundo.montado.itens().stream().filter(i -> i.nome().equals(produto)).findFirst()
                .orElseThrow(() -> new AssertionError("item não encontrado: " + produto));
        assertEquals(0, MundoDoCupom.dinheiro(preco).compareTo(item.precoUnitario()));
    }

    @Então("o pedido é de {string}")
    public void pedidoDaModalidade(String modalidade) {
        assertEquals(modalidade, mundo.montado.modalidade().rotulo());
    }

    @Então("a montagem é recusada com {string}")
    public void montagemRecusada(String mensagem) {
        assertEquals(mensagem, mundo.mensagemDaRecusa());
    }

    @Então("nenhum pedido é montado")
    public void nenhumMontado() {
        assertNull(mundo.montado, "não esperava pedido montado");
    }

    private void montar(String cliente, String nomeDaUnidade, Modalidade modalidade, List<Map<String, String>> linhas,
            boolean enderecoEmZona) {
        String unidadeDoPedido = MundoDoCupom.unidade(nomeDaUnidade);
        Map<String, ProdutoParaVenda> produtos = new HashMap<>();
        mundo.cardapio.values().forEach(produto -> produtos.put(produto.produtoId(), produto));
        List<ItemSolicitado> solicitados = linhas.stream()
                .map(linha -> new ItemSolicitado(idDoProduto(linha.get("produto").strip()),
                        Integer.parseInt(linha.get("quantidade").strip())))
                .toList();
        mundo.montado = null;
        mundo.tentar(() -> {
            mundo.montado = MontagemDoPedido.montar(unidadeDoPedido, MundoDoCupom.cliente(cliente), modalidade,
                    solicitados, unidadeDoPedido.equals(unidade) ? produtos : Map.of(), enderecoEmZona);
            mundo.ciclo = CicloDoPedido.enviado(mundo.agora());
        });
    }

    private static String idDoProduto(String nome) {
        return "produto-" + nome.toLowerCase().replace(' ', '-');
    }
}
