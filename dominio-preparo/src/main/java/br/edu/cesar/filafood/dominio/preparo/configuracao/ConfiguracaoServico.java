package br.edu.cesar.filafood.dominio.preparo.configuracao;

import java.util.Optional;

import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoRepositorio;

/**
 * Serviço de domínio da configuração de preparo (RN 2). A estação tem de ser da unidade e estar
 * ativa: estação inativa não recebe produtos novos (RN 1). A mudança vale para os pedidos criados
 * depois dela, porque o item de preparo grava a estação e o tempo na chegada do pedido.
 */
public class ConfiguracaoServico {

    private final ConfiguracaoRepositorio configuracoes;
    private final EstacaoRepositorio estacoes;

    public ConfiguracaoServico(ConfiguracaoRepositorio configuracoes, EstacaoRepositorio estacoes) {
        if (configuracoes == null || estacoes == null) {
            throw new IllegalArgumentException("os repositórios de configuração e de estações são obrigatórios");
        }
        this.configuracoes = configuracoes;
        this.estacoes = estacoes;
    }

    public ConfiguracaoDePreparo definir(String unidadeId, String produtoId, EstacaoId estacaoId,
            int tempoUnitarioMinutos) {
        if (estacaoId == null) {
            throw new RegraDeNegocioException("escolha a estação do produto");
        }
        EstacaoDePreparo estacao = estacoes.porId(estacaoId).filter(e -> e.unidadeId().equals(unidadeId))
                .orElseThrow(() -> new RegraDeNegocioException("estação não encontrada na unidade"));
        ConfiguracaoDePreparo configuracao = new ConfiguracaoDePreparo(unidadeId, produtoId, estacaoId,
                tempoUnitarioMinutos);
        estacao.exigirAtiva();
        configuracoes.salvar(configuracao);
        return configuracao;
    }

    public Optional<ConfiguracaoDePreparo> doProduto(String unidadeId, String produtoId) {
        return configuracoes.doProduto(unidadeId, produtoId);
    }
}
