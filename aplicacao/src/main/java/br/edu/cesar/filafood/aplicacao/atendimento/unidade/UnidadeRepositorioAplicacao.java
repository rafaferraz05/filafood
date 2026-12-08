package br.edu.cesar.filafood.aplicacao.atendimento.unidade;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.Unidade;

public interface UnidadeRepositorioAplicacao {
    List<Unidade> listar();

    List<Unidade> listarParaHistorico();

    Optional<Unidade> porId(UUID id);

    Optional<Unidade> porIdParaAlterar(UUID id);

    List<Unidade> disponiveisParaEnvio(String regiao);

    void salvar(Unidade unidade);

    boolean temPedidosNaFila(UUID id);

    void excluir(UUID id);
}
