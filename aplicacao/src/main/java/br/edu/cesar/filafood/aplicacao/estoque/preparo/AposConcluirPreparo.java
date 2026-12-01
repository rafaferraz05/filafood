package br.edu.cesar.filafood.aplicacao.estoque.preparo;

/** Efeito colateral da conclusão do preparo, implementado pela entrega (F2). */
@FunctionalInterface
public interface AposConcluirPreparo {

    void pedidoConcluido(String pedidoId);
}
