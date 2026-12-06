package br.edu.cesar.filafood.dominio.vendas;

import java.util.Optional;

/** Porta de saída da configuração do relatório, uma por unidade. */
public interface ConfiguracaoDoRelatorioRepositorio {

    Optional<ConfiguracaoDoRelatorio> daUnidade(String unidadeId);

    void salvar(ConfiguracaoDoRelatorio configuracao);
}
