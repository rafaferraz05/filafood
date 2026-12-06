package br.edu.cesar.filafood.dominio.retirada;

/** F14 RN 1: número de 1 a 999 que identifica o pedido no balcão, mostrado com três dígitos. */
public record Senha(int numero) {

    public static final int MAXIMA = 999;

    public Senha {
        if (numero < 1 || numero > MAXIMA) {
            throw new RegraDeNegocioException("a senha deve conter apenas números");
        }
    }

    /** Lê o que o atendente digitou; "031" e "31" são a mesma senha. */
    public static Senha de(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new RegraDeNegocioException("informe a senha do pedido");
        }
        var limpo = texto.strip();
        if (!limpo.matches("\\d{1,3}")) {
            throw new RegraDeNegocioException("a senha deve conter apenas números");
        }
        return new Senha(Integer.parseInt(limpo));
    }

    @Override
    public String toString() {
        return String.format("%03d", numero);
    }
}
