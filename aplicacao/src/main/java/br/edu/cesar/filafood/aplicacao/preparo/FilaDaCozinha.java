package br.edu.cesar.filafood.aplicacao.preparo;

import java.time.Instant;
import java.util.List;

/**
 * Tela Fila de preparo (F11 RN 4 e RN 5): os pedidos enviados na ordem da fila e os itens dos pedidos
 * em preparo, que cada estação marca prontos. Quando a consulta é da fila de uma estação, só entram
 * os pedidos e os itens dela.
 */
public record FilaDaCozinha(Instant consultadaEm, List<PedidoNaFila> fila, List<ItemEmPreparo> emPreparo,
        long atrasados) {

    public record PedidoNaFila(String pedidoId, String destino, Instant chegada, Instant prazoPrometido, long folga,
            boolean atrasado, List<ItensDaEstacao> itensPorEstacao) {
    }

    public record ItensDaEstacao(String estacao, List<String> itens) {
    }

    public record ItemEmPreparo(String pedidoId, String itemId, String item, String estacaoId, String estacao,
            Instant prazoPrometido, boolean atrasado, boolean pronto) {
    }
}
