package br.edu.cesar.filafood.dominio.preparo.estacao;

import java.util.List;
import java.util.Optional;

/** Porta de persistência das estações de preparo. */
public interface EstacaoRepositorio {

    void salvar(EstacaoDePreparo estacao);

    Optional<EstacaoDePreparo> porId(EstacaoId id);

    /** Busca pelo nome na unidade, sem diferença de maiúsculas. */
    Optional<EstacaoDePreparo> porNome(String unidadeId, String nome);

    List<EstacaoDePreparo> daUnidade(String unidadeId);
}
