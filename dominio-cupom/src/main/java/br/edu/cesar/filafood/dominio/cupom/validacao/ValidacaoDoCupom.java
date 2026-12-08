package br.edu.cesar.filafood.dominio.cupom.validacao;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;

/**
 * Validação do cupom (RN 3). Os critérios são avaliados nesta ordem, e a recusa traz o motivo do
 * primeiro violado: ativo; data atual dentro da validade; unidade do pedido entre as do cupom;
 * subtotal maior ou igual ao valor mínimo; usos totais menores que o limite total; usos do cliente
 * menores que o limite por cliente; e, se o cupom é restrito ao primeiro pedido, o cliente sem pedido
 * anterior fora dos estados recusado e cancelado.
 */
public final class ValidacaoDoCupom {

    private ValidacaoDoCupom() {
    }

    public static void validar(Cupom cupom, ContextoDaValidacao contexto) {
        if (!cupom.isAtivo()) {
            throw new RegraDeNegocioException("o cupom está desativado");
        }
        if (!cupom.vigenteEm(contexto.hoje())) {
            throw new RegraDeNegocioException("o cupom está fora da validade");
        }
        if (!cupom.valeNaUnidade(contexto.unidadeId())) {
            throw new RegraDeNegocioException("o cupom não vale nesta unidade");
        }
        if (contexto.subtotal().compareTo(cupom.valorMinimo()) < 0) {
            throw new RegraDeNegocioException("o subtotal não atinge o valor mínimo do cupom");
        }
        if (contexto.usosDoCupom() >= cupom.limiteTotal()) {
            throw new RegraDeNegocioException("o cupom atingiu o limite total de usos");
        }
        if (contexto.usosDoCliente() >= cupom.limitePorCliente()) {
            throw new RegraDeNegocioException("o cliente atingiu o limite de usos deste cupom");
        }
        if (cupom.somentePrimeiroPedido() && contexto.clienteTemPedidoAnterior()) {
            throw new RegraDeNegocioException("o cupom vale apenas para o primeiro pedido");
        }
    }
}
