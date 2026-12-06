package br.edu.cesar.filafood.dominio.avaliacao;

/** F12 RN 4: comentário opcional, de até 500 caracteres e que não seja só espaços. */
public final class Comentario {

    public static final int MAXIMO = 500;

    private Comentario() {
    }

    /** Devolve o comentário sem espaços nas pontas, ou {@code null} quando não foi informado. */
    public static String validar(String texto) {
        if (texto == null || texto.isEmpty()) {
            return null;
        }
        if (texto.isBlank()) {
            throw new RegraDeNegocioException("o comentário não pode conter apenas espaços");
        }
        var limpo = texto.strip();
        if (limpo.length() > MAXIMO) {
            throw new RegraDeNegocioException("o comentário deve ter no máximo " + MAXIMO + " caracteres");
        }
        return limpo;
    }
}
