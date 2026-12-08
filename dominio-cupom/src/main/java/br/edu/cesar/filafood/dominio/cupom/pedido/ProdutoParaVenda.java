package br.edu.cesar.filafood.dominio.cupom.pedido;

import java.math.BigDecimal;

/**
 * O que a montagem do pedido precisa saber de um produto na unidade (RN 2), já resolvido pela
 * aplicação a partir do cardápio (F6), da ficha técnica (F1 RN 2) e da configuração de preparo
 * (F11 RN 2). O domínio da F10 não conhece esses contextos: recebe só os fatos.
 *
 * @param precoVigente preço do momento, gravado no item e que não muda depois
 */
public record ProdutoParaVenda(String produtoId, String nome, boolean ativoNaUnidade, boolean comFichaTecnica,
        boolean comConfiguracaoDePreparo, BigDecimal precoVigente) {
}
