package br.edu.cesar.filafood.dominio.fidelidade;

final class Validacao {
    private Validacao() { }

    static String texto(String valor, String mensagem) {
        if (valor == null || valor.isBlank()) throw new RegraDeNegocioException(mensagem);
        return valor.strip();
    }

    static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new RegraDeNegocioException(mensagem);
    }
}
