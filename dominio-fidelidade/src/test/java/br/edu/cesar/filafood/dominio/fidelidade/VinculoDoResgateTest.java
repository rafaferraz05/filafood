package br.edu.cesar.filafood.dominio.fidelidade;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

class VinculoDoResgateTest {
    private static final Instant AGORA = Instant.parse("2026-11-29T15:00:00Z");
    private ContaDeFidelidade conta() {
        var c = new ContaDeFidelidade("cliente-1");
        c.creditarEntrega("compra", new BigDecimal("100"), AGORA);
        c.resgatar("r1", new Recompensa("of1", "Lanche", "produto-1", 1, 40, true), AGORA);
        return c;
    }
    private boolean vincular(ContaDeFidelidade c, String pedido) {
        return c.vincularResgate("r1", pedido, "cliente-1", true, true);
    }
    @Test void vinculoNaoRepeteDebito() {
        var c = conta();
        assertTrue(vincular(c, "p1"));
        assertFalse(vincular(c, "p1"));
        assertEquals(60, c.saldo());
        assertEquals(2, c.extrato().size());
        assertEquals("p1", c.resgate("r1").orElseThrow().pedidoId());
    }
    @Test void indisponibilidadeOuPedidoInelegivelPreservamPendencia() {
        var c = conta();
        assertFalse(c.vincularResgate("r1", "p1", "cliente-1", true, false));
        assertFalse(c.vincularResgate("r1", "p1", "cliente-1", false, true));
        assertEquals(Resgate.Estado.PENDENTE, c.resgate("r1").orElseThrow().estado());
        assertTrue(vincular(c, "p2"));
    }
    @Test void rejeitaClienteDiferente() {
        var c = conta();
        assertThrows(RegraDeNegocioException.class,
                () -> c.vincularResgate("r1", "p1", "outro", true, true));
        assertTrue(vincular(c, "p1"));
    }
    @Test void vinculadoNaoPodeSerCanceladoOuUsadoEmOutroPedido() {
        var c = conta(); vincular(c, "p1");
        assertThrows(RegraDeNegocioException.class, () -> c.cancelarResgate("r1", AGORA));
        assertThrows(RegraDeNegocioException.class, () -> vincular(c, "p2"));
        assertEquals(60, c.saldo());
    }
    @Test void cadaMotivoLiberaSemDevolverPontos() {
        for (var motivo : ContaDeFidelidade.MotivoDaLiberacao.values()) {
            var c = conta(); vincular(c, "p1");
            assertTrue(c.liberarResgate("r1", "p1", motivo));
            assertFalse(c.liberarResgate("r1", "p1", motivo));
            assertEquals(60, c.saldo());
            assertEquals(2, c.extrato().size());
            assertTrue(vincular(c, "p2"));
        }
    }
    @Test void eventoAntigoNaoAlteraNovoVinculo() {
        var c = conta(); vincular(c, "p1");
        c.liberarResgate("r1", "p1", ContaDeFidelidade.MotivoDaLiberacao.PEDIDO_CANCELADO);
        assertFalse(vincular(c, "p1"));
        vincular(c, "p2");
        assertFalse(c.concluirResgate("r1", "p1"));
        assertFalse(c.liberarResgate("r1", "p1", ContaDeFidelidade.MotivoDaLiberacao.FALHA_DEFINITIVA));
        assertEquals("p2", c.resgate("r1").orElseThrow().pedidoId());
    }
    @Test void entregaConcluiUmaVezESemNovoCredito() {
        var c = conta(); vincular(c, "p1");
        assertTrue(c.concluirResgate("r1", "p1"));
        assertFalse(c.concluirResgate("r1", "p1"));
        assertThrows(RegraDeNegocioException.class, () -> c.cancelarResgate("r1", AGORA));
        assertThrows(RegraDeNegocioException.class, () -> c.liberarResgate("r1", "p1",
                ContaDeFidelidade.MotivoDaLiberacao.FALHA_DEFINITIVA));
        assertEquals(Resgate.Estado.ENTREGUE, c.resgate("r1").orElseThrow().estado());
        assertEquals(60, c.saldo());
    }
    @Test void pedidoNaoPodeReceberOutroResgate() {
        var c = conta(); vincular(c, "p1");
        c.resgatar("r2", new Recompensa("of2", "Suco", "produto-2", 1, 10, true), AGORA);
        assertThrows(RegraDeNegocioException.class,
                () -> c.vincularResgate("r2", "p1", "cliente-1", true, true));
    }
    @Test void eventoSemVinculoERecusado() {
        var c = conta();
        assertThrows(RegraDeNegocioException.class, () -> c.concluirResgate("r1", "desconhecido"));
        assertEquals(Resgate.Estado.PENDENTE, c.resgate("r1").orElseThrow().estado());
    }
    @Test void doisPedidosConcorrentesNaoConsomemMesmoResgate() throws Exception {
        var c = conta();
        var inicio = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> a = () -> { inicio.await(5, TimeUnit.SECONDS);
                try { return vincular(c, "p1"); } catch (RegraDeNegocioException e) { return false; } };
            Callable<Boolean> b = () -> { inicio.await(5, TimeUnit.SECONDS);
                try { return vincular(c, "p2"); } catch (RegraDeNegocioException e) { return false; } };
            var f1 = pool.submit(a); var f2 = pool.submit(b); inicio.countDown();
            assertNotEquals(f1.get(5, TimeUnit.SECONDS), f2.get(5, TimeUnit.SECONDS));
            assertEquals(60, c.saldo());
        } finally { pool.shutdownNow(); }
    }
}
