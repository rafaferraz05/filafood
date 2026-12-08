package br.edu.cesar.filafood.dominio.preparo.fila;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;

/**
 * Ordem da fila de preparo (RN 4). A fila reúne os pedidos enviados. Primeiro vêm os atrasados, do
 * mais atrasado para o menos; entre os demais, o de menor folga; em empate de folga, o pedido com
 * menos itens; persistindo o empate, o recebido há mais tempo. A ordem é recalculada a cada
 * consulta, e a fila de cada estação segue a ordem dos pedidos que têm item nela.
 *
 * <p>Como a folga do atrasado é negativa, "do mais atrasado para o menos" e "menor folga" são o
 * mesmo critério: a folga crescente, em minutos inteiros.
 */
public final class OrdemDaFila {

    private OrdemDaFila() {
    }

    public static List<PedidoNaCozinha> ordenar(Collection<PedidoNaCozinha> pedidos, Instant agora) {
        return pedidos.stream().filter(pedido -> pedido.estado() == EstadoNaCozinha.ENVIADO)
                .sorted(criterio(agora)).toList();
    }

    public static List<PedidoNaCozinha> daEstacao(Collection<PedidoNaCozinha> pedidos, EstacaoId estacao,
            Instant agora) {
        return ordenar(pedidos, agora).stream().filter(pedido -> pedido.temItemNaEstacao(estacao)).toList();
    }

    public static Comparator<PedidoNaCozinha> criterio(Instant agora) {
        return Comparator.comparingLong((PedidoNaCozinha pedido) -> pedido.folgaEm(agora))
                .thenComparingInt(PedidoNaCozinha::quantidadeDeItens)
                .thenComparing(PedidoNaCozinha::recebidoEm);
    }
}
