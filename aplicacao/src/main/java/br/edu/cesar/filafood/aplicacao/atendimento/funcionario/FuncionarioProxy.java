package br.edu.cesar.filafood.aplicacao.atendimento.funcionario;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;

/** Proxy de proteção entre a tela e o serviço de gestão de funcionários. */
@Component
@Primary
public class FuncionarioProxy implements GestaoDeFuncionarios {

    private final UnidadeDoGestor unidadeDoGestor;
    private final GestaoDeFuncionarios servico;

    public FuncionarioProxy(UnidadeDoGestor unidadeDoGestor,
            @Qualifier("funcionarioServicoAplicacao") GestaoDeFuncionarios servico) {
        this.unidadeDoGestor = unidadeDoGestor;
        this.servico = servico;
    }

    @Override
    public List<FuncionarioResumo> listar(UUID unidadeId) {
        return servico.listar(autorizar(unidadeId));
    }

    @Override
    public FuncionarioResumo obter(UUID unidadeId, UUID funcionarioId) {
        return servico.obter(autorizar(unidadeId), funcionarioId);
    }

    @Override
    public void cadastrar(UUID unidadeId, DadosDoFuncionario dados) {
        servico.cadastrar(autorizar(unidadeId), dados);
    }

    @Override
    public void editar(UUID unidadeId, UUID funcionarioId, DadosDoFuncionario dados) {
        servico.editar(autorizar(unidadeId), funcionarioId, dados);
    }

    @Override
    public void desativar(UUID unidadeId, UUID funcionarioId) {
        servico.desativar(autorizar(unidadeId), funcionarioId);
    }

    @Override
    public void reativar(UUID unidadeId, UUID funcionarioId) {
        servico.reativar(autorizar(unidadeId), funcionarioId);
    }

    @Override
    public void excluir(UUID unidadeId, UUID funcionarioId) {
        servico.excluir(autorizar(unidadeId), funcionarioId);
    }

    private UUID autorizar(UUID unidadeId) {
        return unidadeDoGestor.atual().filter(id -> id.equals(unidadeId))
                .orElseThrow(() -> new RegraDeNegocioException("o gestor só pode acessar funcionários da sua unidade"));
    }
}
