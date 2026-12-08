package br.edu.cesar.filafood.dominio.preparo.prazo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.fila.Destino;
import br.edu.cesar.filafood.dominio.preparo.fila.ItemDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;

/**
 * Estimativa do prazo prometido (RN 3). Ao receber o pedido, para cada estação envolvida, o fim
 * estimado é a carga atual da estação mais o tempo do pedido na estação, que é a soma do tempo
 * unitário vezes a quantidade dos itens dela, dividida pela capacidade e arredondada para cima. As
 * estações trabalham em paralelo: o prazo é o maior fim estimado, somado à hora de recebimento.
 *
 * <p>Se alguma estação envolvida estiver inativa, ou um produto não tiver configuração, o pedido não
 * é criado e o motivo é informado ao cliente. O prazo é gravado e não é recalculado depois.
 */
public final class PrazoPrometido {

    private PrazoPrometido() {
    }

    /** Tempo do pedido na estação, em minutos: tempo total dos itens dividido pela capacidade, para cima. */
    public static int tempoNaEstacao(int minutosDosItens, int capacidade) {
        return Math.ceilDiv(minutosDosItens, capacidade);
    }

    public static PedidoNaCozinha receber(String pedidoId, String unidadeId, Destino destino, Instant recebidoEm,
            List<ItemRecebido> recebidos, Function<String, Optional<ConfiguracaoDePreparo>> configuracaoDoProduto,
            Function<EstacaoId, Optional<EstacaoDePreparo>> estacao, ToIntFunction<EstacaoId> cargaAtual) {
        if (recebidos == null || recebidos.isEmpty()) {
            throw new RegraDeNegocioException("adicione pelo menos um item");
        }
        List<ItemDePreparo> itens = new ArrayList<>();
        Map<EstacaoId, EstacaoDePreparo> envolvidas = new LinkedHashMap<>();
        Map<EstacaoId, Integer> minutosPorEstacao = new LinkedHashMap<>();
        for (ItemRecebido recebido : recebidos) {
            ConfiguracaoDePreparo configuracao = configuracaoDoProduto.apply(recebido.produtoId())
                    .orElseThrow(() -> new RegraDeNegocioException(
                            "o produto " + recebido.nome() + " não tem configuração de preparo na unidade"));
            EstacaoDePreparo daConfiguracao = estacao.apply(configuracao.estacaoId())
                    .orElseThrow(() -> new RegraDeNegocioException("estação não encontrada na unidade"));
            daConfiguracao.exigirAtiva();
            ItemDePreparo item = new ItemDePreparo(UUID.randomUUID(), recebido.produtoId(), recebido.nome(),
                    recebido.quantidade(), daConfiguracao.id(), daConfiguracao.nome(),
                    configuracao.tempoUnitarioMinutos());
            itens.add(item);
            envolvidas.put(daConfiguracao.id(), daConfiguracao);
            minutosPorEstacao.merge(daConfiguracao.id(), item.tempoTotalMinutos(), Integer::sum);
        }
        int maiorFim = 0;
        for (Map.Entry<EstacaoId, Integer> doPedido : minutosPorEstacao.entrySet()) {
            EstacaoDePreparo envolvida = envolvidas.get(doPedido.getKey());
            int fim = cargaAtual.applyAsInt(envolvida.id())
                    + tempoNaEstacao(doPedido.getValue(), envolvida.capacidade());
            maiorFim = Math.max(maiorFim, fim);
        }
        Instant prazo = recebidoEm.plusSeconds(60L * maiorFim);
        return new PedidoNaCozinha(pedidoId, unidadeId, destino, recebidoEm, prazo, itens);
    }
}
