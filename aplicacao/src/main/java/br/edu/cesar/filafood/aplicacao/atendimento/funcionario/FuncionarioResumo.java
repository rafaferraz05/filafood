package br.edu.cesar.filafood.aplicacao.atendimento.funcionario;

import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.Funcionario;

public record FuncionarioResumo(UUID id, String nome, String funcao, String telefone, boolean ativo) {

    static FuncionarioResumo de(Funcionario funcionario) {
        return new FuncionarioResumo(UUID.fromString(funcionario.id()), funcionario.nome(), funcionario.funcao(),
                funcionario.telefone(), funcionario.ativo());
    }
}
