package br.edu.cesar.filafood.aplicacao.preparo;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoServico;
import br.edu.cesar.filafood.dominio.preparo.fila.CargaDasEstacoes;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;

/** Serviço de aplicação da tela Estações (F11 RN 1). Um caso de uso por ação; a regra é do domínio. */
public class EstacaoServicoAplicacao {

    private final EstacaoServico estacoes;
    private final PedidoNaCozinhaRepositorio pedidos;

    public EstacaoServicoAplicacao(EstacaoServico estacoes, PedidoNaCozinhaRepositorio pedidos) {
        this.estacoes = estacoes;
        this.pedidos = pedidos;
    }

    @Transactional(readOnly = true)
    public List<EstacaoResumo> listar(String unidadeId) {
        List<PedidoNaCozinha> abertos = pedidos.abertosDaUnidade(unidadeId);
        return estacoes.daUnidade(unidadeId).stream().map(estacao -> resumo(estacao, abertos)).toList();
    }

    @Transactional
    public EstacaoResumo cadastrar(String unidadeId, String nome, int capacidade) {
        return resumo(estacoes.cadastrar(unidadeId, nome, capacidade), List.of());
    }

    @Transactional
    public EstacaoResumo editar(String estacaoId, String nome, int capacidade) {
        EstacaoDePreparo estacao = estacoes.editar(EstacaoId.de(estacaoId), nome, capacidade);
        return resumo(estacao, pedidos.abertosDaUnidade(estacao.unidadeId()));
    }

    @Transactional
    public EstacaoResumo desativar(String estacaoId) {
        return resumo(estacoes.desativar(EstacaoId.de(estacaoId)), List.of());
    }

    @Transactional
    public EstacaoResumo reativar(String estacaoId) {
        EstacaoDePreparo estacao = estacoes.reativar(EstacaoId.de(estacaoId));
        return resumo(estacao, pedidos.abertosDaUnidade(estacao.unidadeId()));
    }

    private static EstacaoResumo resumo(EstacaoDePreparo estacao, List<PedidoNaCozinha> abertos) {
        return new EstacaoResumo(estacao.id().toString(), estacao.nome(), estacao.capacidade(), estacao.isAtiva(),
                CargaDasEstacoes.daEstacao(estacao.id(), abertos), CargaDasEstacoes.itensPendentes(estacao.id(), abertos));
    }
}
