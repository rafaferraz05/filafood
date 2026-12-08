package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoRepositorio;

/** Implementação JPA da porta {@link ConfiguracaoRepositorio}. */
@Component
class ConfiguracaoRepositorioJpa implements ConfiguracaoRepositorio {

    private final ConfiguracaoPreparoJpaRepository repositorio;
    private final PreparoMapper mapeador;

    ConfiguracaoRepositorioJpa(ConfiguracaoPreparoJpaRepository repositorio, PreparoMapper mapeador) {
        this.repositorio = repositorio;
        this.mapeador = mapeador;
    }

    @Override
    public void salvar(ConfiguracaoDePreparo configuracao) {
        UUID unidade = UUID.fromString(configuracao.unidadeId());
        UUID produto = UUID.fromString(configuracao.produtoId());
        ConfiguracaoPreparoJpa entidade = repositorio.findById(new ConfiguracaoPreparoJpa.Chave(unidade, produto))
                .orElseGet(() -> new ConfiguracaoPreparoJpa(unidade, produto));
        entidade.atualizar(configuracao.estacaoId().valor(), configuracao.tempoUnitarioMinutos());
        repositorio.save(entidade);
    }

    @Override
    public Optional<ConfiguracaoDePreparo> doProduto(String unidadeId, String produtoId) {
        return repositorio.findById(new ConfiguracaoPreparoJpa.Chave(UUID.fromString(unidadeId),
                UUID.fromString(produtoId))).map(mapeador::paraDominio);
    }

    @Override
    public List<ConfiguracaoDePreparo> daUnidade(String unidadeId) {
        return repositorio.findByUnidadeId(UUID.fromString(unidadeId)).stream().map(mapeador::paraDominio).toList();
    }
}
