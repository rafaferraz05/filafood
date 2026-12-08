package br.edu.cesar.filafood.dominio.preparo.prazo;

import java.time.Instant;
import java.util.List;

import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoRepositorio;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoRepositorio;
import br.edu.cesar.filafood.dominio.preparo.fila.CargaDasEstacoes;
import br.edu.cesar.filafood.dominio.preparo.fila.Destino;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;

/**
 * Serviço de domínio do recebimento pela cozinha (RN 3): consulta a configuração de cada produto, a
 * capacidade e a carga atual das estações, estima o prazo prometido e coloca o pedido na fila.
 */
public class RecebimentoNaCozinha {

    private final ConfiguracaoRepositorio configuracoes;
    private final EstacaoRepositorio estacoes;
    private final PedidoNaCozinhaRepositorio pedidos;

    public RecebimentoNaCozinha(ConfiguracaoRepositorio configuracoes, EstacaoRepositorio estacoes,
            PedidoNaCozinhaRepositorio pedidos) {
        if (configuracoes == null || estacoes == null || pedidos == null) {
            throw new IllegalArgumentException("os repositórios da cozinha são obrigatórios");
        }
        this.configuracoes = configuracoes;
        this.estacoes = estacoes;
        this.pedidos = pedidos;
    }

    /** Estima o prazo sem gravar: a montagem confere antes de criar o pedido. */
    public PedidoNaCozinha estimar(String pedidoId, String unidadeId, Destino destino, Instant recebidoEm,
            List<ItemRecebido> itens) {
        List<PedidoNaCozinha> abertos = pedidos.abertosDaUnidade(unidadeId);
        return PrazoPrometido.receber(pedidoId, unidadeId, destino, recebidoEm, itens,
                produto -> configuracoes.doProduto(unidadeId, produto),
                id -> estacoes.porId(id).filter(estacao -> estacao.unidadeId().equals(unidadeId)),
                id -> CargaDasEstacoes.daEstacao(id, abertos));
    }

    /** Estima o prazo e grava o pedido na fila de preparo. */
    public PedidoNaCozinha receber(String pedidoId, String unidadeId, Destino destino, Instant recebidoEm,
            List<ItemRecebido> itens) {
        PedidoNaCozinha pedido = estimar(pedidoId, unidadeId, destino, recebidoEm, itens);
        pedidos.salvar(pedido);
        return pedido;
    }
}
