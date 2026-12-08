package br.edu.cesar.filafood.dominio.preparo;

/**
 * Recusa de uma operação por regra de negócio da F11. A mensagem é a que a tela mostra e a que os
 * cenários BDD verificam. Cada contexto tem a sua exceção.
 */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
