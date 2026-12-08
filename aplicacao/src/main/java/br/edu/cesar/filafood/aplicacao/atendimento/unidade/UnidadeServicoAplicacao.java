package br.edu.cesar.filafood.aplicacao.atendimento.unidade;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.atendimento.Unidade;

@Service
@Transactional
public class UnidadeServicoAplicacao {

    private final UnidadeRepositorioAplicacao unidades;

    public UnidadeServicoAplicacao(UnidadeRepositorioAplicacao unidades) {
        this.unidades = unidades;
    }

    @Transactional(readOnly = true)
    public List<UnidadeResumo> listar() {
        return unidades.listar().stream().map(UnidadeResumo::de).toList();
    }

    @Transactional(readOnly = true)
    public UnidadeResumo obter(UUID id) {
        return unidades.porId(id).map(UnidadeResumo::de).orElseThrow(UnidadeServicoAplicacao::naoEncontrada);
    }

    public void cadastrar(String nome, String regiao, String telefone, List<String> regioesAdicionais) {
        unidades.salvar(new Unidade(UUID.randomUUID().toString(), nome, regiao, telefone, regioesAdicionais));
    }

    public void editar(UUID id, String nome, String regiao, String telefone, List<String> regioesAdicionais) {
        alterar(id, unidade -> unidade.editar(nome, regiao, telefone, regioesAdicionais));
    }

    public void desativar(UUID id) {
        alterar(id, Unidade::desativar);
    }

    public void reativar(UUID id) {
        alterar(id, Unidade::reativar);
    }

    public void pausar(UUID id, String motivo) {
        alterar(id, unidade -> unidade.pausar(motivo));
    }

    public void retomar(UUID id) {
        alterar(id, Unidade::retomar);
    }

    @Transactional(readOnly = true)
    public List<UnidadeResumo> listarParaHistorico() {
        return unidades.listarParaHistorico().stream().map(UnidadeResumo::de).toList();
    }

    public void excluir(UUID id) {
        bloquearCadastro(id);
        if (unidades.temPedidosNaFila(id)) {
            throw new RegraDeNegocioException("a unidade tem pedidos na fila");
        }
        unidades.excluir(id);
    }

    public void bloquearCadastro(UUID id) {
        unidades.porIdParaAlterar(id).orElseThrow(UnidadeServicoAplicacao::naoEncontrada);
    }

    private void alterar(UUID id, Consumer<Unidade> operacao) {
        Unidade unidade = unidades.porIdParaAlterar(id).orElseThrow(UnidadeServicoAplicacao::naoEncontrada);
        operacao.accept(unidade);
        unidades.salvar(unidade);
    }

    private static RegraDeNegocioException naoEncontrada() {
        return new RegraDeNegocioException("unidade não encontrada");
    }
}
