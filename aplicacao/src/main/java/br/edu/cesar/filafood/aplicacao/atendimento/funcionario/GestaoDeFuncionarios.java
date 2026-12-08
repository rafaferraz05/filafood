package br.edu.cesar.filafood.aplicacao.atendimento.funcionario;

import java.util.List;
import java.util.UUID;

public interface GestaoDeFuncionarios {
    void excluir(UUID unidadeId, UUID funcionarioId);

    List<FuncionarioResumo> listar(UUID unidadeId);

    FuncionarioResumo obter(UUID unidadeId, UUID funcionarioId);

    void cadastrar(UUID unidadeId, DadosDoFuncionario dados);

    void editar(UUID unidadeId, UUID funcionarioId, DadosDoFuncionario dados);

    void desativar(UUID unidadeId, UUID funcionarioId);

    void reativar(UUID unidadeId, UUID funcionarioId);
}
