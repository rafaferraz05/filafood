package br.edu.cesar.filafood.aplicacao.avaliacao;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.avaliacao.Avaliacao;
import br.edu.cesar.filafood.dominio.avaliacao.AvaliacaoRepositorio;
import br.edu.cesar.filafood.dominio.avaliacao.AvaliacaoServico;

/**
 * Serviço de aplicação da F12: registra a avaliação do cliente e consulta as da unidade. A identidade
 * do cliente e da unidade vem do chamador (sessão), nunca da tela.
 */
public class AvaliacaoServicoAplicacao {

    private final AvaliacaoServico servico;
    private final AvaliacaoRepositorio repositorio;
    private final NomesDosProdutos produtos;

    public AvaliacaoServicoAplicacao(AvaliacaoServico servico, AvaliacaoRepositorio repositorio,
            NomesDosProdutos produtos) {
        this.servico = servico;
        this.repositorio = repositorio;
        this.produtos = produtos;
    }

    /** F12 RN 1 a 3: nota de 1 a 5, comentário opcional, um pedido concluído do próprio cliente. */
    @Transactional
    public void registrar(String clienteId, String pedidoId, String nota, String comentario) {
        servico.registrar(pedidoId, clienteId, nota, comentario);
    }

    /** A avaliação do pedido, se já houver (F12 RN 3: o pedido é avaliado uma única vez). */
    @Transactional(readOnly = true)
    public Optional<AvaliacaoDoPedido> doPedido(String pedidoId) {
        return repositorio.porPedido(pedidoId).map(AvaliacaoServicoAplicacao::paraDto);
    }

    /** F12 RN 4 e RN 5: média, distribuição e comentários da unidade, com filtro opcional por produto. */
    @Transactional(readOnly = true)
    public AvaliacoesDaUnidade consultar(String unidadeId, String produtoId) {
        var resumo = servico.consultar(unidadeId, produtoId == null || produtoId.isBlank() ? null : produtoId);
        Set<String> citados = new LinkedHashSet<>();
        resumo.avaliacoes().forEach(avaliacao -> citados.addAll(avaliacao.produtos()));
        return new AvaliacoesDaUnidade(resumo, produtos.nomes(citados));
    }

    /** Produtos que aparecem em alguma avaliação da unidade, em ordem alfabética, para o filtro. */
    @Transactional(readOnly = true)
    public List<ProdutoAvaliado> produtosAvaliados(String unidadeId) {
        Set<String> ids = new LinkedHashSet<>();
        for (Avaliacao avaliacao : repositorio.daUnidade(unidadeId)) {
            ids.addAll(avaliacao.getProdutos());
        }
        Map<String, String> nomes = produtos.nomes(ids);
        return ids.stream().filter(nomes::containsKey).map(id -> new ProdutoAvaliado(id, nomes.get(id)))
                .sorted(Comparator.comparing(produto -> produto.nome().toLowerCase())).toList();
    }

    private static AvaliacaoDoPedido paraDto(Avaliacao avaliacao) {
        return new AvaliacaoDoPedido(avaliacao.getNota().valor(), avaliacao.getComentario(),
                avaliacao.getRegistradaEm());
    }
}
