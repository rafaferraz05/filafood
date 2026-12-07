package br.edu.cesar.filafood.apresentacao.layout;

/** Exibe os telefones com DDD já normalizados pelo domínio de atendimento. */
public final class Telefones {

    private Telefones() {
    }

    public static String formatado(String telefone) {
        if (telefone.isEmpty()) {
            return "—";
        }
        int sufixo = telefone.length() - 4;
        return "(" + telefone.substring(0, 2) + ") " + telefone.substring(2, sufixo) + "-" + telefone.substring(sufixo);
    }
}
