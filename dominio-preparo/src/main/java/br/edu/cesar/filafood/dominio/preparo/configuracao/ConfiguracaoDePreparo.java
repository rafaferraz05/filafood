package br.edu.cesar.filafood.dominio.preparo.configuracao;

import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;

/**
 * Configuração de preparo do produto na unidade (RN 2): uma única estação e o tempo de preparo
 * unitário, em minutos, maior que zero. Produto sem configuração não pode ser vendido, como o
 * produto sem ficha técnica (F1 RN 2).
 */
public record ConfiguracaoDePreparo(String unidadeId, String produtoId, EstacaoId estacaoId,
        int tempoUnitarioMinutos) {

    public ConfiguracaoDePreparo {
        if (unidadeId == null || unidadeId.isBlank()) {
            throw new RegraDeNegocioException("informe a unidade do produto");
        }
        if (produtoId == null || produtoId.isBlank()) {
            throw new RegraDeNegocioException("informe o produto");
        }
        if (estacaoId == null) {
            throw new RegraDeNegocioException("escolha a estação do produto");
        }
        if (tempoUnitarioMinutos <= 0) {
            throw new RegraDeNegocioException("o tempo de preparo deve ser maior que zero");
        }
    }
}
