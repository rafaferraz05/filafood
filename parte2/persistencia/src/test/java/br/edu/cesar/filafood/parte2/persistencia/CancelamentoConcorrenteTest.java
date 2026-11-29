package br.edu.cesar.filafood.parte2.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.cesar.filafood.parte2.persistencia.Pedidos.Estado;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Corrida entre cancelar e iniciar o preparo, resolvida pelo UPDATE ... WHERE estado = 'ENVIADO'. */
class CancelamentoConcorrenteTest extends BancoDeTeste {

    private static final int RODADAS = 200;

    private final Pedidos pedidos = new Pedidos();
    private final BaixaDeEstoque baixa = new BaixaDeEstoque();
    private ExecutorService threads;

    @BeforeEach
    void preparar() throws SQLException {
        executar("DELETE FROM pedidos");
        executar("DELETE FROM estoque");
        threads = Executors.newFixedThreadPool(2);
    }

    @AfterEach
    void encerrar() {
        threads.shutdownNow();
    }

    @Test
    void emCadaCorridaExatamenteUmVence() throws Exception {
        int preparosVencedores = 0;
        for (int rodada = 0; rodada < RODADAS; rodada++) {
            String id = "corrida-" + rodada;
            registrar(id);

            Boolean[] vencedores = correr(
                    () -> emTransacao(c -> pedidos.iniciarPreparo(c, id)),
                    () -> emTransacao(c -> pedidos.cancelar(c, id, "cliente desistiu")));

            assertNotEquals(vencedores[0], vencedores[1], "rodada " + rodada + ": só um pode vencer");
            Estado esperado = vencedores[0] ? Estado.EM_PREPARO : Estado.CANCELADO;
            assertEquals(esperado, estado(id));
            if (vencedores[0]) {
                preparosVencedores++;
            }
        }
        System.out.printf("[corrida] %d rodadas: preparo venceu %d, cancelamento venceu %d%n",
                RODADAS, preparosVencedores, RODADAS - preparosVencedores);
    }

    @Test
    void preparoComBaixaContraCancelamentoNuncaConsomeInsumoDePedidoCancelado() throws Exception {
        executar("INSERT INTO estoque (insumo, saldo) VALUES ('Pao', " + RODADAS + ")");
        int preparos = 0;
        for (int rodada = 0; rodada < RODADAS; rodada++) {
            String id = "baixa-" + rodada;
            registrar(id);

            // O que o consumidor do restaurante faz: inicia o preparo e baixa na mesma transação.
            Boolean[] vencedores = correr(
                    () -> emTransacao(c -> pedidos.iniciarPreparo(c, id)
                            && baixa.baixar(c, List.of(new ItemDoPedido("Pao", 1)))),
                    () -> emTransacao(c -> pedidos.cancelar(c, id, "cliente desistiu")));

            assertNotEquals(vencedores[0], vencedores[1]);
            if (vencedores[0]) {
                preparos++;
            }
        }
        assertEquals(RODADAS - preparos, saldo("Pao"), "só os pedidos em preparo consumiram Pão");
    }

    @Test
    void naoCancelaPedidoQueJaEstaEmPreparo() throws SQLException {
        registrar("p1");
        assertTrue(emTransacao(c -> pedidos.iniciarPreparo(c, "p1")));

        assertFalse(emTransacao(c -> pedidos.cancelar(c, "p1", "tarde demais")));
        assertEquals(Estado.EM_PREPARO, estado("p1"));
    }

    @Test
    void naoIniciaPreparoDePedidoCancelado() throws SQLException {
        registrar("p2");
        assertTrue(emTransacao(c -> pedidos.cancelar(c, "p2", "cliente desistiu")));

        assertFalse(emTransacao(c -> pedidos.iniciarPreparo(c, "p2")));
        assertEquals(Estado.CANCELADO, estado("p2"));
    }

    @Test
    void concluiSoAPartirDeEmPreparo() throws SQLException {
        registrar("p3");
        assertFalse(emTransacao(c -> pedidos.concluir(c, "p3")));

        assertTrue(emTransacao(c -> pedidos.iniciarPreparo(c, "p3")));
        assertTrue(emTransacao(c -> pedidos.concluir(c, "p3")));
        assertEquals(Estado.CONCLUIDO, estado("p3"));
    }

    @Test
    void recusaRegistraOMotivo() throws SQLException {
        registrar("p4");
        assertTrue(emTransacao(c -> pedidos.recusar(c, "p4", "saldo insuficiente de Pao")));
        assertEquals(Estado.RECUSADO, estado("p4"));

        assertThrows(IllegalArgumentException.class,
                () -> emTransacao(c -> pedidos.cancelar(c, "p4", " ")));
    }

    @Test
    void bancoRejeitaEstadoInvalidoEDesfechoSemMotivo() throws SQLException {
        registrar("p5");
        assertEquals("23514", assertThrows(SQLException.class,
                () -> executar("UPDATE pedidos SET estado = 'PERDIDO' WHERE id = 'p5'")).getSQLState());
        assertEquals("23514", assertThrows(SQLException.class,
                () -> executar("UPDATE pedidos SET estado = 'CANCELADO' WHERE id = 'p5'")).getSQLState());
    }

    private void registrar(String id) throws SQLException {
        try (Connection c = conectar()) {
            pedidos.registrarEnviado(c, id, "centro");
        }
    }

    private Estado estado(String id) throws SQLException {
        try (Connection c = conectar()) {
            return pedidos.estado(c, id).orElseThrow();
        }
    }

    /** Larga as duas transações ao mesmo tempo e devolve {preparo venceu, cancelamento venceu}. */
    private Boolean[] correr(Corredor preparo, Corredor cancelamento) throws Exception {
        CountDownLatch largada = new CountDownLatch(1);
        Future<Boolean> a = threads.submit(() -> { largada.await(); return preparo.correr(); });
        Future<Boolean> b = threads.submit(() -> { largada.await(); return cancelamento.correr(); });
        largada.countDown();
        return new Boolean[] {a.get(), b.get()};
    }

    @FunctionalInterface
    private interface Corredor {
        boolean correr() throws SQLException;
    }
}
