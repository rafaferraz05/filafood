package br.edu.cesar.filafood.dominio.avaliacao;

/** F12 RN 2: a nota é um número inteiro de 1 a 5. */
public record Nota(int valor) {

    static final String MENSAGEM = "a nota deve ser um número inteiro de 1 a 5";

    public Nota {
        if (valor < 1 || valor > 5) {
            throw new RegraDeNegocioException(MENSAGEM);
        }
    }

    /** Aceita o texto digitado no formulário; "3,5", "abc" e "6" são recusados. */
    public static Nota de(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new RegraDeNegocioException("informe a nota de 1 a 5");
        }
        try {
            return new Nota(Integer.parseInt(texto.strip()));
        } catch (NumberFormatException e) {
            throw new RegraDeNegocioException(MENSAGEM);
        }
    }
}
