package br.edu.cesar.filafood.dominio.avaliacao;

import java.time.Clock;

/**
 * Serviço de domínio da avaliação: registra (RN 1 a 5) e consulta (RN 6) sempre pelas portas.
 * Não conhece Spring: é instanciado no composition root da apresentação.
 */
public class AvaliacaoServico {

    private final AvaliacaoRepositorio repositorio;
    private final PedidoDaAvaliacao pedidos;
    private final Clock relogio;

    public AvaliacaoServico(AvaliacaoRepositorio repositorio, PedidoDaAvaliacao pedidos, Clock relogio) {
        if (repositorio == null || pedidos == null || relogio == null) {
            throw new IllegalArgumentException("repositório, pedidos e relógio são obrigatórios");
        }
        this.repositorio = repositorio;
        this.pedidos = pedidos;
        this.relogio = relogio;
    }

    public Avaliacao registrar(String pedidoId, String clienteId, String nota, String comentario) {
        var pedido = pedidos.porId(pedidoId)
                .orElseThrow(() -> new RegraDeNegocioException("pedido não encontrado"));
        if (repositorio.porPedido(pedidoId).isPresent()) {
            throw new RegraDeNegocioException("este pedido já foi avaliado");
        }
        var avaliacao = Avaliacao.registrar(AvaliacaoId.novo(), pedido, clienteId, nota, comentario,
                relogio.instant());
        repositorio.salvar(avaliacao);
        return avaliacao;
    }

    /** {@code produtoId} nulo consulta a unidade inteira. */
    public ResumoDasAvaliacoes consultar(String unidadeId, String produtoId) {
        if (unidadeId == null || unidadeId.isBlank()) {
            throw new RegraDeNegocioException("informe a unidade");
        }
        var lista = produtoId == null || produtoId.isBlank()
                ? repositorio.daUnidade(unidadeId)
                : repositorio.daUnidadeComProduto(unidadeId, produtoId);
        return ResumoDasAvaliacoes.de(lista);
    }
}
