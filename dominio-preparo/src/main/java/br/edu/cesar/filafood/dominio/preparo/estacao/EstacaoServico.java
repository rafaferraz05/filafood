package br.edu.cesar.filafood.dominio.preparo.estacao;

import java.util.List;

import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.preparo.fila.CargaDasEstacoes;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;

/**
 * Serviço de domínio das estações (RN 1): nome único na unidade, edição e estado. Estação com itens
 * na fila não pode ser desativada, para não deixar item sem quem o prepare.
 */
public class EstacaoServico {

    private final EstacaoRepositorio estacoes;
    private final PedidoNaCozinhaRepositorio pedidos;

    public EstacaoServico(EstacaoRepositorio estacoes, PedidoNaCozinhaRepositorio pedidos) {
        if (estacoes == null || pedidos == null) {
            throw new IllegalArgumentException("os repositórios de estações e de pedidos são obrigatórios");
        }
        this.estacoes = estacoes;
        this.pedidos = pedidos;
    }

    public EstacaoDePreparo cadastrar(String unidadeId, String nome, int capacidade) {
        EstacaoDePreparo estacao = new EstacaoDePreparo(EstacaoId.novo(), unidadeId, nome, capacidade);
        exigirNomeLivre(estacao.unidadeId(), estacao.nome(), estacao.id());
        estacoes.salvar(estacao);
        return estacao;
    }

    public EstacaoDePreparo editar(EstacaoId id, String nome, int capacidade) {
        EstacaoDePreparo estacao = obter(id);
        EstacaoDePreparo conferida = new EstacaoDePreparo(id, estacao.unidadeId(), nome, capacidade);
        exigirNomeLivre(estacao.unidadeId(), conferida.nome(), id);
        estacao.alterar(nome, capacidade);
        estacoes.salvar(estacao);
        return estacao;
    }

    public EstacaoDePreparo desativar(EstacaoId id) {
        EstacaoDePreparo estacao = obter(id);
        if (CargaDasEstacoes.itensPendentes(id, pedidos.abertosDaUnidade(estacao.unidadeId())) > 0) {
            throw new RegraDeNegocioException("a estação tem itens na fila e não pode ser desativada");
        }
        estacao.desativar();
        estacoes.salvar(estacao);
        return estacao;
    }

    public EstacaoDePreparo reativar(EstacaoId id) {
        EstacaoDePreparo estacao = obter(id);
        estacao.reativar();
        estacoes.salvar(estacao);
        return estacao;
    }

    public EstacaoDePreparo obter(EstacaoId id) {
        return estacoes.porId(id).orElseThrow(() -> new RegraDeNegocioException("estação não encontrada"));
    }

    public List<EstacaoDePreparo> daUnidade(String unidadeId) {
        return estacoes.daUnidade(unidadeId);
    }

    private void exigirNomeLivre(String unidadeId, String nome, EstacaoId dona) {
        estacoes.porNome(unidadeId, nome).filter(existente -> !existente.id().equals(dona)).ifPresent(existente -> {
            throw new RegraDeNegocioException("já existe estação com este nome na unidade");
        });
    }
}
