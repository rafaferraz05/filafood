package br.edu.cesar.filafood.dominio.cupom;

/**
 * Recusa de uma operação por regra de negócio da F10. A mensagem é a que a tela mostra e a que os
 * cenários BDD verificam.
 *
 * <p>Cada contexto tem a sua exceção, como o estoque e a entrega: compartilhar exceção entre
 * contextos criaria acoplamento por um detalhe que não é do domínio.
 */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
