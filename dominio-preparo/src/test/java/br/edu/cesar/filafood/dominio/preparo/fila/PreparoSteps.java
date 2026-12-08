package br.edu.cesar.filafood.dominio.preparo.fila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import br.edu.cesar.filafood.dominio.preparo.suporte.MundoDaCozinha;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos do início e da conclusão do preparo (F11 RN 5). A baixa da F1 é um dublê que registra a chamada. */
public class PreparoSteps {

    private final MundoDaCozinha mundo;

    public PreparoSteps(MundoDaCozinha mundo) {
        this.mundo = mundo;
    }

    @Quando("a cozinha inicia o preparo do {string} às {string} e a baixa do estoque é aceita")
    public void iniciaComBaixaAceita(String pedido, String hora) {
        iniciar(pedido, hora, Optional.empty());
    }

    @Quando("a cozinha inicia o preparo do {string} às {string} e a baixa do estoque é recusada por {string}")
    public void iniciaComBaixaRecusada(String pedido, String hora, String motivo) {
        iniciar(pedido, hora, Optional.of(motivo));
    }

    @Quando("a {string} marca pronto o item {string} do {string} às {string}")
    public void marcaPronto(String estacao, String produto, String pedido, String hora) {
        PedidoNaCozinha naCozinha = mundo.pedido(pedido);
        ItemDePreparo item = naCozinha.itens().stream().filter(i -> i.nome().equals(produto)).findFirst()
                .orElseThrow(() -> new AssertionError("item não encontrado: " + produto));
        mundo.tentar(() -> naCozinha.marcarPronto(item.id(), mundo.estacao(estacao).id(), MundoDaCozinha.as(hora)));
    }

    @Dado("a {string} marcou pronto o item {string} do {string} às {string}")
    public void marcouPronto(String estacao, String produto, String pedido, String hora) {
        marcaPronto(estacao, produto, pedido, hora);
        mundo.semRecusa();
    }

    @Dado("o {string} foi cancelado")
    public void foiCancelado(String pedido) {
        mundo.pedido(pedido).cancelar();
    }

    @Então("o {string} fica {string}")
    public void fica(String pedido, String estado) {
        mundo.semRecusa();
        assertEquals(estado, mundo.pedido(pedido).estado().rotulo());
    }

    @Então("a baixa do estoque foi acionada para o {string}")
    public void baixaAcionada(String pedido) {
        assertTrue(mundo.baixasAcionadas.contains(pedido), "esperava a baixa do estoque acionada");
    }

    @Então("a baixa do estoque não foi acionada")
    public void baixaNaoAcionada() {
        assertTrue(mundo.baixasAcionadas.isEmpty(), "não esperava a baixa do estoque");
    }

    @Então("o {string} sai da fila de preparo")
    public void saiDaFila(String pedido) {
        assertFalse(OrdemDaFila.ordenar(mundo.pedidos.abertosDaUnidade(mundo.unidade), MundoDaCozinha.as("19:31"))
                .stream().anyMatch(p -> p.pedidoId().equals(pedido)), "não esperava o pedido na fila");
    }

    @Então("o motivo da recusa do {string} é {string}")
    public void motivoDaRecusa(String pedido, String motivo) {
        assertEquals(motivo, mundo.pedido(pedido).motivoRecusa());
    }

    @Então("o {string} foi concluído às {string}")
    public void concluidoAs(String pedido, String hora) {
        assertEquals(hora, MundoDaCozinha.hora(mundo.pedido(pedido).concluidoEm().orElseThrow()));
    }

    @Então("o {string} fica disponível para a {string}")
    public void disponivelPara(String pedido, String destino) {
        destino(pedido, destino);
    }

    @Então("o {string} segue para a {string}")
    public void destino(String pedido, String destino) {
        assertEquals(EstadoNaCozinha.CONCLUIDO, mundo.pedido(pedido).estado());
        assertEquals(destino, mundo.pedido(pedido).destino().rotulo());
    }

    @Então("a operação é recusada com {string}")
    public void operacaoRecusada(String mensagem) {
        assertEquals(mensagem, mundo.mensagemDaRecusa());
    }

    private void iniciar(String pedido, String hora, Optional<String> recusaDaBaixa) {
        PedidoNaCozinha naCozinha = mundo.pedido(pedido);
        mundo.tentar(() -> naCozinha.iniciarPreparo(MundoDaCozinha.as(hora), () -> {
            mundo.baixasAcionadas.add(pedido);
            return recusaDaBaixa;
        }));
    }
}
