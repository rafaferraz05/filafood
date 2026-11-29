package br.edu.cesar.filafood.parte2.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BaixaDeEstoqueTest extends BancoDeTeste {

    private final BaixaDeEstoque baixa = new BaixaDeEstoque();

    @BeforeEach
    void estoqueInicial() throws SQLException {
        executar("DELETE FROM estoque");
        executar("INSERT INTO estoque (insumo, saldo) VALUES ('Pao', 10), ('Carne', 10), ('Queijo', 10)");
    }

    @Test
    void baixaTodosOsInsumosQuandoHaSaldo() throws Exception {
        boolean baixou = emTransacao(c -> baixa.baixar(c, List.of(
                new ItemDoPedido("Pao", 2), new ItemDoPedido("Carne", 3), new ItemDoPedido("Pao", 1))));

        assertTrue(baixou);
        assertEquals(7, saldo("Pao"));
        assertEquals(7, saldo("Carne"));
        assertEquals(10, saldo("Queijo"));
    }

    @Test
    void insumoSemSaldoRecusaOPedidoInteiroSemBaixaParcial() throws Exception {
        // Carne vem antes de Pao na ordem fixa: a linha da Carne já foi baixada quando o Pao falha.
        boolean baixou = emTransacao(c -> baixa.baixar(c, List.of(
                new ItemDoPedido("Pao", 11), new ItemDoPedido("Carne", 1))));

        assertFalse(baixou);
        assertEquals(10, saldo("Pao"));
        assertEquals(10, saldo("Carne"), "o rollback desfaz a baixa da Carne");
    }

    @Test
    void insumoInexistenteRecusaOPedido() throws Exception {
        assertFalse(emTransacao(c -> baixa.baixar(c, List.of(new ItemDoPedido("Tomate", 1)))));
    }

    @Test
    void cinquentaPedidosConcorrentesParaSaldoDezAprovamExatamenteDez() throws Exception {
        List<Boolean> resultados = emParalelo(50, i ->
                emTransacao(c -> baixa.baixar(c, List.of(new ItemDoPedido("Pao", 1)))));

        assertEquals(10, resultados.stream().filter(b -> b).count());
        assertEquals(0, saldo("Pao"), "nunca negativo, nunca sobra");
    }

    @Test
    void pedidosComInsumosEmOrdemInversaNaoEntramEmDeadlock() throws Exception {
        executar("UPDATE estoque SET saldo = 100000");
        // Metade pede Pao+Carne, metade Carne+Pao. Sem a ordem fixa o Postgres abortaria
        // alguma das transações com deadlock_detected (40P01) e emTransacao lançaria a exceção.
        List<Boolean> resultados = emParalelo(400, i -> emTransacao(c -> baixa.baixar(c,
                i % 2 == 0
                        ? List.of(new ItemDoPedido("Pao", 1), new ItemDoPedido("Carne", 1))
                        : List.of(new ItemDoPedido("Carne", 1), new ItemDoPedido("Pao", 1)))));

        assertTrue(resultados.stream().allMatch(b -> b));
        assertEquals(100000 - 400, saldo("Pao"));
        assertEquals(100000 - 400, saldo("Carne"));
    }

    @Test
    void necessidadeSomaPorInsumoEmOrdemAlfabetica() {
        var necessidade = BaixaDeEstoque.necessidadePorInsumo(List.of(
                new ItemDoPedido("Queijo", 1), new ItemDoPedido("Carne", 2), new ItemDoPedido("Queijo", 3)));

        assertIterableEquals(List.of("Carne", "Queijo"), necessidade.keySet());
        assertEquals(4, necessidade.get("Queijo"));
    }

    /** Dispara {@code total} tarefas ao mesmo tempo (16 conexões) e devolve os resultados. */
    private static <T> List<T> emParalelo(int total, TarefaIndexada<T> tarefa) throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(16);
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<T>> futuros = new ArrayList<>();
            for (int i = 0; i < total; i++) {
                int indice = i;
                Callable<T> chamada = () -> {
                    largada.await();
                    return tarefa.executar(indice);
                };
                futuros.add(threads.submit(chamada));
            }
            largada.countDown();
            List<T> resultados = new ArrayList<>();
            for (Future<T> futuro : futuros) {
                resultados.add(futuro.get());
            }
            return resultados;
        } finally {
            threads.shutdownNow();
        }
    }

    @FunctionalInterface
    private interface TarefaIndexada<T> {
        T executar(int indice) throws Exception;
    }
}
