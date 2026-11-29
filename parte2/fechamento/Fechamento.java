import java.util.*;
import java.util.concurrent.*;

public class Fechamento {

    record Item(int produto, int quantidade) {}
    record Pedido(List<Item> itens) {}

    static final List<Map<String, Integer>> FICHAS = List.of(
        Map.of("Pao", 1, "Carne", 150, "Queijo", 30),
        Map.of("Batata", 200, "Oleo", 20),
        Map.of("Pao", 1, "Frango", 120, "Queijo", 30)
    );

    static List<Pedido> gerarPedidos(int total) {
        Random random = new Random(42);
        List<Pedido> pedidos = new ArrayList<>();

        for (int i = 0; i < total; i++) {
            List<Item> itens = new ArrayList<>();
            int quantidadeItens = random.nextInt(3) + 1;

            for (int j = 0; j < quantidadeItens; j++) {
                itens.add(new Item(
                    random.nextInt(FICHAS.size()),
                    random.nextInt(5) + 1
                ));
            }

            pedidos.add(new Pedido(itens));
        }

        return pedidos;
    }

    static Map<String, Long> sequencial(List<Pedido> pedidos) {
        Map<String, Long> consumo = new HashMap<>();

        for (Pedido pedido : pedidos) {
            for (Item item : pedido.itens()) {
                FICHAS.get(item.produto()).forEach(
                    (ingrediente, quantidade) ->
                        consumo.merge(
                            ingrediente,
                            (long) quantidade * item.quantidade(),
                            Long::sum
                        )
                );
            }
        }

        return consumo;
    }

    static Map<String, Long> paralelo(List<Pedido> pedidos, int threads) {
        ForkJoinPool pool = new ForkJoinPool(threads);

        try {
            return pool.submit(() ->
                pedidos.parallelStream()
                    .collect(
                        HashMap<String, Long>::new,
                        (consumo, pedido) -> {
                            for (Item item : pedido.itens()) {
                                FICHAS.get(item.produto()).forEach(
                                    (ingrediente, quantidade) ->
                                        consumo.merge(
                                            ingrediente,
                                            (long) quantidade * item.quantidade(),
                                            Long::sum
                                        )
                                );
                            }
                        },
                        (a, b) -> b.forEach(
                            (ingrediente, quantidade) ->
                                a.merge(ingrediente, quantidade, Long::sum)
                        )
                    )
            ).join();
        } finally {
            pool.shutdown();
        }
    }

    public static void main(String[] args) {
        List<Pedido> pedidos = gerarPedidos(2_000_000);
        int[] configuracoes = {1, 2, 4, 8, 16};
        int repeticoes = 5;

        System.out.println("Pedidos: " + pedidos.size());
        System.out.println("Processadores logicos: " +
            Runtime.getRuntime().availableProcessors());

        var referencia = sequencial(pedidos);

        System.out.println("\nAquecendo JVM...");

        for (int i = 0; i < 3; i++) {
            sequencial(pedidos);

            for (int threads : configuracoes) {
                paralelo(pedidos, threads);
            }
        }

        System.out.println("\n===== BENCHMARK =====");

        double tempoSeq = 0;

        for (int i = 0; i < repeticoes; i++) {
            long inicio = System.nanoTime();
            var resultado = sequencial(pedidos);
            tempoSeq += (System.nanoTime() - inicio) / 1e6;

            if (!referencia.equals(resultado)) {
                throw new IllegalStateException("Resultados diferentes!");
            }
        }

        tempoSeq /= repeticoes;

        System.out.printf("Sequencial: %.2f ms%n", tempoSeq);

        for (int threads : configuracoes) {
            double tempoPar = 0;

            for (int i = 0; i < repeticoes; i++) {
                long inicio = System.nanoTime();
                var resultado = paralelo(pedidos, threads);
                tempoPar += (System.nanoTime() - inicio) / 1e6;

                if (!referencia.equals(resultado)) {
                    throw new IllegalStateException("Resultados diferentes!");
                }
            }

            tempoPar /= repeticoes;

            System.out.printf(
                "%d threads | Media: %.2f ms | Speedup: %.2fx%n",
                threads, tempoPar, tempoSeq / tempoPar
            );
        }

        System.out.println("\nResultados iguais: true");
        System.out.println("Benchmark finalizado!");
    }
}