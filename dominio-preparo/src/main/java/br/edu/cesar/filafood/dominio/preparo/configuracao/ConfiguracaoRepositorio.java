package br.edu.cesar.filafood.dominio.preparo.configuracao;

import java.util.List;
import java.util.Optional;

/** Porta de persistência das configurações de preparo: uma por produto e unidade. */
public interface ConfiguracaoRepositorio {

    /** Grava ou substitui a configuração do produto na unidade. */
    void salvar(ConfiguracaoDePreparo configuracao);

    Optional<ConfiguracaoDePreparo> doProduto(String unidadeId, String produtoId);

    List<ConfiguracaoDePreparo> daUnidade(String unidadeId);
}
