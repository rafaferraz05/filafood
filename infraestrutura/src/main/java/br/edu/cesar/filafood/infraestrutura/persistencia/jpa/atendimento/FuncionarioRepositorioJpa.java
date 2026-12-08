package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.atendimento;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import br.edu.cesar.filafood.aplicacao.atendimento.funcionario.FuncionarioRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.Funcionario;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;

@Repository
class FuncionarioRepositorioJpa implements FuncionarioRepositorioAplicacao {

    private final EntityManager em;

    FuncionarioRepositorioJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public List<Funcionario> daUnidade(UUID unidadeId) {
        return em.createQuery("""
                select f from FuncionarioJpa f where f.unidadeId = :unidadeId and not f.excluido
                  and exists (select 1 from UnidadeJpa u where u.id = f.unidadeId and not u.excluida)
                order by lower(f.nome), f.id
                """, FuncionarioJpa.class).setParameter("unidadeId", unidadeId)
                .getResultList().stream().map(FuncionarioJpa::paraDominio).toList();
    }

    @Override
    public Optional<Funcionario> porId(UUID unidadeId, UUID funcionarioId) {
        return Optional.ofNullable(consulta(unidadeId, funcionarioId).getSingleResultOrNull())
                .map(FuncionarioJpa::paraDominio);
    }

    @Override
    public Optional<Funcionario> porIdParaAlterar(UUID unidadeId, UUID funcionarioId) {
        return Optional.ofNullable(consulta(unidadeId, funcionarioId).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getSingleResultOrNull()).map(FuncionarioJpa::paraDominio);
    }

    @Override
    public void salvar(Funcionario funcionario) {
        em.merge(new FuncionarioJpa(funcionario));
    }

    @Override
    public void excluir(UUID unidadeId, UUID funcionarioId) {
        var entidade = consulta(unidadeId, funcionarioId).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getSingleResultOrNull();
        if (entidade == null) {
            throw new RegraDeNegocioException("funcionário não encontrado nesta unidade");
        }
        entidade.excluir();
    }

    private TypedQuery<FuncionarioJpa> consulta(UUID unidadeId, UUID funcionarioId) {
        return em.createQuery("""
                select f from FuncionarioJpa f where f.unidadeId = :unidadeId and f.id = :id and not f.excluido
                  and exists (select 1 from UnidadeJpa u where u.id = f.unidadeId and not u.excluida)
                """, FuncionarioJpa.class).setParameter("unidadeId", unidadeId).setParameter("id", funcionarioId);
    }
}
