package br.edu.cesar.filafood.aplicacao.atendimento.funcionario;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.Funcionario;

public interface FuncionarioRepositorioAplicacao {
    void excluir(UUID unidadeId, UUID funcionarioId);

    List<Funcionario> daUnidade(UUID unidadeId);

    Optional<Funcionario> porId(UUID unidadeId, UUID funcionarioId);

    Optional<Funcionario> porIdParaAlterar(UUID unidadeId, UUID funcionarioId);

    void salvar(Funcionario funcionario);
}
