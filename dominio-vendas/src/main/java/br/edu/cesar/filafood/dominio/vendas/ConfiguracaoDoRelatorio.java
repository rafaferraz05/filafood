package br.edu.cesar.filafood.dominio.vendas;

/** F13 RN 1: quantos produtos o ranking mostra (1 a 50, padrão 10), por unidade. */
public record ConfiguracaoDoRelatorio(String unidadeId, int quantidadeDoRanking) {

    public static final int PADRAO = 10;

    public ConfiguracaoDoRelatorio {
        if (quantidadeDoRanking < 1 || quantidadeDoRanking > 50) {
            throw new RegraDeNegocioException("a quantidade do ranking deve ficar entre 1 e 50");
        }
    }

    public static ConfiguracaoDoRelatorio padrao(String unidadeId) {
        return new ConfiguracaoDoRelatorio(unidadeId, PADRAO);
    }
}
