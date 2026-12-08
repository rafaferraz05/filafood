package br.edu.cesar.filafood.aplicacao.avaliacao;

import java.util.Map;

import br.edu.cesar.filafood.dominio.avaliacao.ResumoDasAvaliacoes;

/** Resumo das avaliações da unidade e o nome dos produtos que elas citam (F12 RN 4 e RN 5). */
public record AvaliacoesDaUnidade(ResumoDasAvaliacoes resumo, Map<String, String> nomesDosProdutos) {

    public AvaliacoesDaUnidade {
        nomesDosProdutos = Map.copyOf(nomesDosProdutos);
    }
}
