package br.edu.cesar.filafood.aplicacao.avaliacao;

import java.util.Collection;
import java.util.Map;

/** Porta de leitura: nome dos produtos, para a tela mostrar o que cada avaliação cita (F12 RN 5). */
public interface NomesDosProdutos {

    /** Produto desconhecido fica de fora do mapa. */
    Map<String, String> nomes(Collection<String> produtoIds);
}
