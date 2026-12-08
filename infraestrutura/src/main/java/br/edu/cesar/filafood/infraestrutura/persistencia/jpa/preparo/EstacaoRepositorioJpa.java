package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoRepositorio;

/** Implementação JPA da porta {@link EstacaoRepositorio}. */
@Component
class EstacaoRepositorioJpa implements EstacaoRepositorio {

    private final EstacaoPreparoJpaRepository repositorio;
    private final PreparoMapper mapeador;

    EstacaoRepositorioJpa(EstacaoPreparoJpaRepository repositorio, PreparoMapper mapeador) {
        this.repositorio = repositorio;
        this.mapeador = mapeador;
    }

    @Override
    public void salvar(EstacaoDePreparo estacao) {
        EstacaoPreparoJpa entidade = repositorio.findById(estacao.id().valor())
                .orElseGet(() -> new EstacaoPreparoJpa(estacao.id().valor(), UUID.fromString(estacao.unidadeId())));
        mapeador.atualizar(entidade, estacao);
        repositorio.save(entidade);
    }

    @Override
    public Optional<EstacaoDePreparo> porId(EstacaoId id) {
        return repositorio.findById(id.valor()).map(mapeador::paraDominio);
    }

    @Override
    public Optional<EstacaoDePreparo> porNome(String unidadeId, String nome) {
        return repositorio.findByUnidadeIdAndNomeIgnoreCase(UUID.fromString(unidadeId), nome.strip())
                .map(mapeador::paraDominio);
    }

    @Override
    public List<EstacaoDePreparo> daUnidade(String unidadeId) {
        return repositorio.findByUnidadeIdOrderByNomeAsc(UUID.fromString(unidadeId)).stream()
                .map(mapeador::paraDominio).toList();
    }
}
