package br.edu.cesar.filafood.aplicacao.atendimento.funcionario;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeServicoAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.Funcionario;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;

@Service
@Transactional
class FuncionarioServicoAplicacao implements GestaoDeFuncionarios {

    private final FuncionarioRepositorioAplicacao funcionarios;
    private final UnidadeServicoAplicacao unidades;

    FuncionarioServicoAplicacao(FuncionarioRepositorioAplicacao funcionarios, UnidadeServicoAplicacao unidades) {
        this.funcionarios = funcionarios;
        this.unidades = unidades;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FuncionarioResumo> listar(UUID unidadeId) {
        return funcionarios.daUnidade(unidadeId).stream().map(FuncionarioResumo::de).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FuncionarioResumo obter(UUID unidadeId, UUID funcionarioId) {
        return funcionarios.porId(unidadeId, funcionarioId).map(FuncionarioResumo::de)
                .orElseThrow(FuncionarioServicoAplicacao::naoEncontrado);
    }

    @Override
    public void cadastrar(UUID unidadeId, DadosDoFuncionario dados) {
        unidades.bloquearCadastro(unidadeId);
        funcionarios.salvar(new Funcionario(UUID.randomUUID().toString(), unidadeId.toString(),
                dados.nome(), dados.funcao(), dados.telefone()));
    }

    @Override
    public void editar(UUID unidadeId, UUID funcionarioId, DadosDoFuncionario dados) {
        alterar(unidadeId, funcionarioId, funcionario -> funcionario.editar(dados.nome(), dados.funcao(), dados.telefone()));
    }

    @Override
    public void desativar(UUID unidadeId, UUID funcionarioId) {
        alterar(unidadeId, funcionarioId, Funcionario::desativar);
    }

    @Override
    public void reativar(UUID unidadeId, UUID funcionarioId) {
        alterar(unidadeId, funcionarioId, Funcionario::reativar);
    }

    @Override
    public void excluir(UUID unidadeId, UUID funcionarioId) {
        unidades.bloquearCadastro(unidadeId);
        funcionarios.excluir(unidadeId, funcionarioId);
    }

    private void alterar(UUID unidadeId, UUID funcionarioId, Consumer<Funcionario> operacao) {
        unidades.bloquearCadastro(unidadeId);
        Funcionario funcionario = funcionarios.porIdParaAlterar(unidadeId, funcionarioId)
                .orElseThrow(FuncionarioServicoAplicacao::naoEncontrado);
        operacao.accept(funcionario);
        funcionarios.salvar(funcionario);
    }

    private static RegraDeNegocioException naoEncontrado() {
        return new RegraDeNegocioException("funcionário não encontrado nesta unidade");
    }
}
