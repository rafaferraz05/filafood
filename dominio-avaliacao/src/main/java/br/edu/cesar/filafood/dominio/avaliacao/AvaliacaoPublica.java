package br.edu.cesar.filafood.dominio.avaliacao;

import java.time.Instant;
import java.util.List;

/** F12 RN 6: o que a consulta mostra. Não há dado pessoal do cliente neste tipo. */
public record AvaliacaoPublica(int nota, String comentario, Instant registradaEm, List<String> produtos) {

    static AvaliacaoPublica de(Avaliacao a) {
        return new AvaliacaoPublica(a.getNota().valor(), a.getComentario(), a.getRegistradaEm(), a.getProdutos());
    }
}
