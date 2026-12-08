package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.atendimento;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.atendimento.Funcionario;
import br.edu.cesar.filafood.dominio.vendas.FuncionarioDaUnidade;
import br.edu.cesar.filafood.dominio.vendas.FuncionariosDaUnidade;
import br.edu.cesar.filafood.dominio.vendas.Funcao;
import jakarta.persistence.EntityManager;

/** Adaptador da porta {@link FuncionariosDaUnidade}: o cadastro da F5 lido pela F13 (RN 1). */
@Component
class FuncionariosDaUnidadeJpa implements FuncionariosDaUnidade {

    private final EntityManager em;

    FuncionariosDaUnidadeJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<FuncionarioDaUnidade> porId(String funcionarioId) {
        try {
            FuncionarioJpa entidade = em.find(FuncionarioJpa.class, UUID.fromString(funcionarioId));
            if (entidade == null) {
                return Optional.empty();
            }
            Funcionario funcionario = entidade.paraDominio();
            var unidade = em.find(UnidadeJpa.class, UUID.fromString(funcionario.unidadeId()));
            return Optional.of(new FuncionarioDaUnidade(funcionario.id(), funcionario.unidadeId(),
                    Funcao.valueOf(funcionario.funcao().toUpperCase(java.util.Locale.ROOT)),
                    funcionario.ativo() && unidade != null && !unidade.excluida()));
        } catch (IllegalArgumentException invalido) {
            return Optional.empty();
        }
    }
}
