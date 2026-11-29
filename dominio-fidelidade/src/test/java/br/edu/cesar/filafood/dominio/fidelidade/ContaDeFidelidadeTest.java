package br.edu.cesar.filafood.dominio.fidelidade;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ContaDeFidelidadeTest {
    private static final Instant AGORA = Instant.parse("2026-11-29T15:00:00Z");
    private ContaDeFidelidade conta(long pontos) {
        ContaDeFidelidade conta = new ContaDeFidelidade("cliente-1");
        if (pontos > 0) conta.creditarEntrega("pedido-inicial", BigDecimal.valueOf(pontos), AGORA);
        return conta;
    }
    private Recompensa oferta(long custo) {
        return new Recompensa("REC01", "Clássico de presente", "produto-1", 1, custo, true);
    }

    @Test void contaComecaZerada() {
        var c = conta(0);
        assertEquals(0, c.saldo());
        assertTrue(c.extrato().isEmpty());
        assertTrue(c.resgates().isEmpty());
    }
    @Test void creditaUmaVezPorPedidoEIgnoraEscalaDecimal() {
        var c = conta(0);
        assertTrue(c.creditarEntrega("p1", new BigDecimal("39.90"), AGORA));
        assertFalse(c.creditarEntrega("p1", new BigDecimal("39.900"), AGORA.plusSeconds(1)));
        assertEquals(39, c.saldo());
        assertEquals(1, c.extrato().size());
    }
    @Test void rejeitaRepeticaoComValorDivergente() {
        var c = conta(39);
        assertThrows(RegraDeNegocioException.class,
                () -> c.creditarEntrega("pedido-inicial", new BigDecimal("40"), AGORA));
        assertEquals(39, c.saldo());
        assertEquals(1, c.extrato().size());
    }
    @Test void registraEntregaSemPontosParaImpedirCreditoPosteriorDivergente() {
        var c = conta(0);
        c.creditarEntrega("p1", new BigDecimal("0.99"), AGORA);
        assertEquals(0, c.saldo());
        assertFalse(c.creditarEntrega("p1", new BigDecimal("0.99"), AGORA));
        assertThrows(RegraDeNegocioException.class,
                () -> c.creditarEntrega("p1", BigDecimal.TEN, AGORA));
    }
    @Test void rejeitaNegativoSemAlterarConta() {
        var c = conta(0);
        assertThrows(RegraDeNegocioException.class,
                () -> c.creditarEntrega("p1", new BigDecimal("-0.01"), AGORA));
        assertTrue(c.extrato().isEmpty());
    }
    @Test void excessoDePontosNaoGravaParcialmente() {
        var c = conta(Long.MAX_VALUE);
        assertThrows(RegraDeNegocioException.class,
                () -> c.creditarEntrega("p2", BigDecimal.ONE, AGORA));
        assertEquals(Long.MAX_VALUE, c.saldo());
        assertEquals(1, c.extrato().size());
    }
    @Test void resgateRepetidoNaoDebitaDuasVezes() {
        var c = conta(120);
        var r = oferta(80);
        var primeiro = c.resgatar("r1", r, AGORA);
        assertEquals(primeiro, c.resgatar("r1", r, AGORA));
        assertEquals(40, c.saldo());
        assertEquals(1, c.resgates().size());
        assertEquals(2, c.extrato().size());
    }
    @Test void saldoInsuficienteNaoCriaResgate() {
        var c = conta(40);
        assertThrows(RegraDeNegocioException.class, () -> c.resgatar("r1", oferta(80), AGORA));
        assertEquals(40, c.saldo());
        assertTrue(c.resgates().isEmpty());
        assertEquals(1, c.extrato().size());
    }
    @Test void cancelamentoRepetidoDevolveUmaVez() {
        var c = conta(120);
        var r = oferta(80);
        c.resgatar("r1", r, AGORA);
        assertTrue(c.cancelarResgate("r1", AGORA));
        assertFalse(c.cancelarResgate("r1", AGORA));
        assertEquals(120, c.saldo());
        assertEquals(Resgate.Estado.CANCELADO, c.resgate("r1").orElseThrow().estado());
        assertEquals(3, c.extrato().size());
        assertEquals(Resgate.Estado.CANCELADO, c.resgatar("r1", r, AGORA).estado());
        assertEquals(120, c.saldo());
    }
    @Test void idDeResgateNaoPodeSerReutilizadoParaOutraOferta() {
        var c = conta(120);
        c.resgatar("r1", oferta(80), AGORA);
        var outra = new Recompensa("REC02", "Outra", "p2", 1, 10, true);
        assertThrows(RegraDeNegocioException.class, () -> c.resgatar("r1", outra, AGORA));
        assertEquals(40, c.saldo());
    }
    @Test void edicaoEExclusaoNaoMudamResgateConfirmado() {
        var c = conta(120);
        var r = oferta(80);
        var resgate = c.resgatar("r1", r, AGORA);
        r.editar("Especial", "p2", 2, 90, true);
        r.excluir();
        assertEquals(resgate, c.resgatar("r1", r, AGORA));
        assertEquals(80, resgate.oferta().custoEmPontos());
        assertEquals("produto-1", resgate.oferta().produtoId());
        assertEquals(1, resgate.oferta().quantidade());
        assertThrows(RegraDeNegocioException.class, () -> c.resgatar("r2", r, AGORA));
        c.cancelarResgate("r1", AGORA);
        assertEquals(120, c.saldo());
    }
    @Test void contaDeOutroClienteNaoEnxergaNemCancelaResgate() {
        var c = conta(120);
        c.resgatar("r1", oferta(80), AGORA);
        var outra = new ContaDeFidelidade("cliente-2");
        assertTrue(outra.resgates().isEmpty());
        assertThrows(RegraDeNegocioException.class, () -> outra.cancelarResgate("r1", AGORA));
        assertEquals(40, c.saldo());
    }
    @Test void colecoesNaoPermitemMutacaoExterna() {
        var c = conta(120);
        var fotografia = c.extrato();
        assertThrows(UnsupportedOperationException.class, () -> fotografia.clear());
        c.resgatar("r1", oferta(80), AGORA);
        assertEquals(1, fotografia.size());
        assertThrows(UnsupportedOperationException.class, () -> c.resgates().clear());
    }
    @Test void instanteInvalidoNaoDebita() {
        var c = conta(120);
        assertThrows(NullPointerException.class, () -> c.resgatar("r1", oferta(80), null));
        assertEquals(120, c.saldo());
        assertTrue(c.resgates().isEmpty());
    }
    @Test void doisResgatesConcorrentesNaoGastamMesmoSaldo() throws Exception {
        var c = conta(120);
        var r = oferta(80);
        AtomicInteger sucessos = new AtomicInteger();
        disputar(() -> { try { c.resgatar("r1", r, AGORA); sucessos.incrementAndGet(); }
                         catch (RegraDeNegocioException erro) { assertEquals("saldo de pontos insuficiente", erro.getMessage()); } },
                 () -> { try { c.resgatar("r2", r, AGORA); sucessos.incrementAndGet(); }
                         catch (RegraDeNegocioException erro) { assertEquals("saldo de pontos insuficiente", erro.getMessage()); } });
        assertEquals(1, sucessos.get());
        assertEquals(40, c.saldo());
        assertEquals(1, c.resgates().size());
    }
    @Test void duasConfirmacoesConcorrentesCreditamUmaVez() throws Exception {
        var c = conta(0);
        Runnable confirmar = () -> c.creditarEntrega("p1", new BigDecimal("39.90"), AGORA);
        disputar(confirmar, confirmar);
        assertEquals(39, c.saldo());
        assertEquals(1, c.extrato().size());
    }
    @Test void doisCancelamentosConcorrentesDevolvemUmaVez() throws Exception {
        var c = conta(120);
        c.resgatar("r1", oferta(80), AGORA);
        Runnable cancelar = () -> c.cancelarResgate("r1", AGORA);
        disputar(cancelar, cancelar);
        assertEquals(120, c.saldo());
        assertEquals(3, c.extrato().size());
    }
    private void disputar(Runnable a, Runnable b) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch prontas = new CountDownLatch(2);
        CountDownLatch iniciar = new CountDownLatch(1);
        try {
            var tarefas = List.of(a, b).stream().map(acao -> pool.submit(() -> {
                prontas.countDown();
                try { if (!iniciar.await(5, TimeUnit.SECONDS)) throw new AssertionError("barreira não liberada"); }
                catch (InterruptedException erro) { Thread.currentThread().interrupt(); throw new AssertionError(erro); }
                acao.run();
            })).toList();
            assertTrue(prontas.await(5, TimeUnit.SECONDS));
            iniciar.countDown();
            for (Future<?> tarefa : tarefas) tarefa.get(5, TimeUnit.SECONDS);
        } finally { iniciar.countDown(); pool.shutdownNow(); assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS)); }
    }
}
