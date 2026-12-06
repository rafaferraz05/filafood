package br.edu.cesar.filafood.dominio.avaliacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Estado novo por cenário (picocontainer). Todos os efeitos passam pelo domínio de src/main. */
public class AvaliacaoSteps {

    private static final Instant AGORA = Instant.parse("2026-12-05T15:00:00Z");

    private final AvaliacaoEmMemoria repositorio = new AvaliacaoEmMemoria();
    private final Map<String, PedidoAvaliavel> pedidos = new java.util.HashMap<>();
    private final AvaliacaoServico servico = new AvaliacaoServico(repositorio,
            id -> Optional.ofNullable(pedidos.get(id)), Clock.fixed(AGORA, ZoneOffset.UTC));
    private final AtomicInteger seq = new AtomicInteger();

    private String unidade;
    private List<String> produtos;
    private String clienteDoPedido;
    private Avaliacao ultima;
    private String erro;
    private ResumoDasAvaliacoes resumo;

    @Dado("a unidade {string} com o pedido {string} do cliente {string} com os produtos {string} e {string}")
    public void pedidoBase(String unidade, String pedido, String cliente, String p1, String p2) {
        this.unidade = unidade;
        this.clienteDoPedido = cliente;
        this.produtos = List.of(p1, p2);
        pedidos.put(pedido, new PedidoAvaliavel(pedido, cliente, unidade, false, produtos));
    }

    @Dado("que o pedido {string} está {string}")
    public void estado(String pedido, String estado) {
        var atual = pedidos.get(pedido);
        pedidos.put(pedido, new PedidoAvaliavel(pedido, atual.clienteId(), atual.unidadeId(),
                estado.equals("concluído"), atual.produtos()));
    }

    @Quando("o cliente {string} avalia o pedido {string} com nota {string} e comentário {string}")
    public void avalia(String cliente, String pedido, String nota, String comentario) {
        tentar(() -> servico.registrar(pedido, cliente, nota, comentario));
    }

    @Quando("o cliente {string} avalia o pedido {string} com nota {string} e um comentário de {int} caracteres")
    public void avaliaComTamanho(String cliente, String pedido, String nota, int tamanho) {
        tentar(() -> servico.registrar(pedido, cliente, nota, "a".repeat(tamanho)));
    }

    @Dado("avaliações da unidade {string} com as notas {int}, {int} e {int}, sendo {int} com comentário")
    public void tresAvaliacoes(String unidade, int n1, int n2, int n3, int comComentario) {
        semear(unidade, new int[] { n1, n2, n3 }, comComentario);
    }

    @Dado("avaliações da unidade {string} com as notas {int}, {int}, {int} e {int}, sendo {int} com comentário")
    public void quatroAvaliacoes(String unidade, int n1, int n2, int n3, int n4, int comComentario) {
        semear(unidade, new int[] { n1, n2, n3, n4 }, comComentario);
    }

    private void semear(String unidade, int[] notas, int comComentario) {
        for (int i = 0; i < notas.length; i++) {
            var id = "seed-" + seq.incrementAndGet();
            pedidos.put(id, new PedidoAvaliavel(id, "cliente-" + id, unidade, true, produtos));
            servico.registrar(id, "cliente-" + id, String.valueOf(notas[i]), i < comComentario ? "Comentário " + i : "");
        }
    }

    @Quando("consulto as avaliações da unidade {string}")
    public void consultaUnidade(String unidade) {
        resumo = servico.consultar(unidade, null);
    }

    @Quando("consulto as avaliações do produto {string} da unidade {string}")
    public void consultaProduto(String produto, String unidade) {
        resumo = servico.consultar(unidade, produto);
    }

    @Então("a avaliação é registrada")
    public void registrada() {
        assertNull(erro, "recusa inesperada: " + erro);
        assertNotNull(ultima);
    }

    @Então("a avaliação é recusada com {string}")
    public void recusada(String mensagem) {
        assertEquals(mensagem, erro);
    }

    @Então("existe {int} avaliação do pedido {string}")
    public void quantidade(int esperado, String pedido) {
        assertEquals(esperado, repositorio.porPedido(pedido).isPresent() ? 1 : 0);
    }

    @Então("a nota registrada é {int}")
    public void nota(int esperada) {
        assertEquals(esperada, repositorio.porPedido("1337").orElseThrow().getNota().valor());
    }

    @Então("a avaliação não tem comentário")
    public void semComentario() {
        assertNull(ultima.getComentario());
    }

    @Então("a avaliação guarda o pedido {string} e a unidade {string}")
    public void vinculo(String pedido, String unidade) {
        assertEquals(pedido, ultima.getPedidoId());
        assertEquals(unidade, ultima.getUnidadeId());
    }

    @Então("a avaliação guarda os produtos {string} e {string}")
    public void produtos(String p1, String p2) {
        assertEquals(List.of(p1, p2), ultima.getProdutos());
    }

    @Então("a avaliação tem data e hora de registro")
    public void dataHora() {
        assertEquals(AGORA, ultima.getRegistradaEm());
    }

    @Então("o total é {int} e a nota média é {string}")
    public void totalEMedia(int total, String media) {
        assertEquals(total, resumo.total());
        assertEquals(media, resumo.media().toPlainString().replace('.', ','));
    }

    @Então("o total é {int} e não há nota média")
    public void totalSemMedia(int total) {
        assertEquals(total, resumo.total());
        assertNull(resumo.media());
    }

    @Então("{int} têm comentário")
    public void comentarios(int esperado) {
        assertEquals(esperado, resumo.comComentario());
    }

    @Então("a distribuição tem {int} avaliação de nota 5, {int} de nota 4 e {int} de nota 3")
    public void distribuicao(int n5, int n4, int n3) {
        assertEquals(n5, resumo.distribuicao().get(5));
        assertEquals(n4, resumo.distribuicao().get(4));
        assertEquals(n3, resumo.distribuicao().get(3));
    }

    @Então("as avaliações listadas mostram nota, comentário, produtos e data, e nenhum dado do cliente")
    public void semDadosPessoais() {
        var campos = Arrays.stream(AvaliacaoPublica.class.getRecordComponents()).map(c -> c.getName()).toList();
        assertEquals(List.of("nota", "comentario", "registradaEm", "produtos"), campos);
        assertFalse(resumo.avaliacoes().isEmpty());
    }

    private void tentar(Runnable acao) {
        erro = null;
        try {
            acao.run();
            ultima = repositorio.daUnidade(unidade).stream().reduce((a, b) -> b).orElse(null);
        } catch (RegraDeNegocioException e) {
            erro = e.getMessage();
        }
    }
}
