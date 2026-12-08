package br.edu.cesar.filafood.dominio.preparo.prazo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.CargaDasEstacoes;
import br.edu.cesar.filafood.dominio.preparo.fila.Destino;
import br.edu.cesar.filafood.dominio.preparo.fila.EstadoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.ItemDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.suporte.MundoDaCozinha;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos da estimativa do prazo prometido (F11 RN 3). */
public class PrazoSteps {

    private final MundoDaCozinha mundo;
    private final Map<String, Integer> cargaNoRecebimento = new HashMap<>();
    private int pedidosDeCarga;

    public PrazoSteps(MundoDaCozinha mundo) {
        this.mundo = mundo;
    }

    /** A carga vem de um pedido enviado com um item pendente na estação, do tamanho pedido. */
    @Dado("a carga da {string} é de {int} minutos")
    public void cargaDaEstacao(String nome, int minutos) {
        EstacaoDePreparo estacao = mundo.estacao(nome);
        ItemDePreparo item = new ItemDePreparo(UUID.randomUUID(), "produto-carga", "carga", 1, estacao.id(),
                estacao.nome(), minutos);
        mundo.pedidos.salvar(PedidoNaCozinha.reconstituir("carga-" + (++pedidosDeCarga), mundo.unidade,
                Destino.ENTREGA, MundoDaCozinha.as("18:30"), MundoDaCozinha.as("20:30"), List.of(item),
                EstadoNaCozinha.ENVIADO, null, null, ""));
    }

    @Quando("a unidade recebe o pedido {string} às {string} com:")
    public void recebe(String pedido, String hora, List<Map<String, String>> linhas) {
        List<PedidoNaCozinha> abertos = mundo.pedidos.abertosDaUnidade(mundo.unidade);
        mundo.estacoes.daUnidade(mundo.unidade).forEach(estacao -> cargaNoRecebimento.put(estacao.nome(),
                CargaDasEstacoes.daEstacao(estacao.id(), abertos)));
        List<ItemRecebido> itens = linhas.stream().map(linha -> new ItemRecebido(
                MundoDaCozinha.produto(linha.get("produto").strip()), linha.get("produto").strip(),
                Integer.parseInt(linha.get("quantidade").strip()))).toList();
        mundo.tentar(() -> mundo.recebimento.receber(pedido, mundo.unidade, Destino.ENTREGA, MundoDaCozinha.as(hora),
                itens));
    }

    @Dado("a unidade recebeu o pedido {string} às {string} com:")
    public void recebeu(String pedido, String hora, List<Map<String, String>> linhas) {
        recebe(pedido, hora, linhas);
        mundo.semRecusa();
    }

    @Então("o prazo prometido do {string} é {string}")
    public void prazoEh(String pedido, String hora) {
        mundo.semRecusa();
        assertEquals(hora, MundoDaCozinha.hora(mundo.pedido(pedido).prazoPrometido()));
    }

    @Então("o prazo prometido do {string} continua {string}")
    public void prazoContinua(String pedido, String hora) {
        assertEquals(hora, MundoDaCozinha.hora(mundo.pedido(pedido).prazoPrometido()));
    }

    @Então("a carga da {string} no recebimento era de {int} minutos")
    public void cargaNoRecebimento(String estacao, int minutos) {
        assertEquals(minutos, cargaNoRecebimento.get(estacao));
    }

    @Então("o pedido é recusado com {string}")
    public void pedidoRecusado(String mensagem) {
        assertEquals(mensagem, mundo.mensagemDaRecusa());
    }

    @Então("a fila de preparo está vazia")
    public void filaVazia() {
        assertTrue(mundo.pedidos.abertosDaUnidade(mundo.unidade).isEmpty(), "esperava a fila de preparo vazia");
    }

    @Então("o item {string} do {string} guarda {int} minutos na {string}")
    public void itemGuarda(String produto, String pedido, int minutos, String estacao) {
        ItemDePreparo item = mundo.pedido(pedido).itens().stream().filter(i -> i.nome().equals(produto)).findFirst()
                .orElseThrow(() -> new AssertionError("item não encontrado: " + produto));
        assertEquals(minutos, item.tempoUnitarioMinutos());
        assertEquals(mundo.estacao(estacao).id(), item.estacaoId());
    }
}
