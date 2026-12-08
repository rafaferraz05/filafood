package br.edu.cesar.filafood.aplicacao.preparo;

import java.util.Optional;

/**
 * Linha da tela Preparo dos produtos (F11 RN 2): o produto da unidade, a configuração dele e se pode
 * ser vendido. A situação junta a ficha técnica (F1 RN 2) e a configuração de preparo.
 */
public record ProdutoDoPreparo(String produtoId, String nome, Optional<String> estacaoId, Optional<String> estacao,
        Optional<Integer> tempoMinutos, Situacao situacao) {

    public enum Situacao {
        PODE_SER_VENDIDO("pode ser vendido"),
        ESTACAO_INATIVA("estação inativa"),
        SEM_CONFIGURACAO("sem configuração"),
        SEM_FICHA_TECNICA("sem ficha técnica");

        private final String rotulo;

        Situacao(String rotulo) {
            this.rotulo = rotulo;
        }

        public String rotulo() {
            return rotulo;
        }
    }
}
