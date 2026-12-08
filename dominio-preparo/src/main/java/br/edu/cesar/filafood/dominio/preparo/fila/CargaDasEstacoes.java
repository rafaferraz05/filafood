package br.edu.cesar.filafood.dominio.preparo.fila;

import java.util.Collection;
import java.util.List;

import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;

/**
 * Carga da estação: soma, em minutos, do tempo de preparo dos itens da estação que ainda não estão
 * prontos, em pedidos enviados ou em preparo. O tempo de preparo de um item é o tempo unitário vezes
 * a quantidade. A carga não é dividida pela capacidade: quem divide é o tempo do pedido na estação
 * (decisão 2 de {@code docs/prototipos/CUPOM-E-PREPARO.md}).
 */
public final class CargaDasEstacoes {

    private CargaDasEstacoes() {
    }

    public static int daEstacao(EstacaoId estacao, Collection<PedidoNaCozinha> pedidos) {
        return pedidos.stream().mapToInt(pedido -> pedido.pendenteNaEstacao(estacao)).sum();
    }

    /** Itens pendentes na estação, em pedidos abertos: a desativação é recusada se houver algum. */
    public static long itensPendentes(EstacaoId estacao, Collection<PedidoNaCozinha> pedidos) {
        return pedidos.stream().filter(pedido -> pedido.estado().isAberto())
                .flatMap(pedido -> pedido.itens().stream())
                .filter(item -> item.estacaoId().equals(estacao) && !item.isPronto()).count();
    }

    /** Carga de cada estação, para o painel e para a estação de maior carga do alerta (RN 6). */
    public static List<Carga> daUnidade(Collection<EstacaoDePreparo> estacoes, Collection<PedidoNaCozinha> pedidos) {
        return estacoes.stream().map(estacao -> new Carga(estacao, daEstacao(estacao.id(), pedidos),
                itensPendentes(estacao.id(), pedidos))).toList();
    }

    public record Carga(EstacaoDePreparo estacao, int minutos, long itens) {
    }
}
