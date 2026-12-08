/**
 * Contexto do pedido com cupom de desconto (F10): cadastro de cupom (RN 1), montagem do pedido com o
 * preço do momento (RN 2), validação do cupom (RN 3), desconto e total (RN 4), estados do pedido
 * (RN 5) e cancelamento com liberação do uso do cupom (RN 6).
 *
 * <p>Domínio puro: não depende de Spring, JPA, Vaadin nem de outro {@code dominio-*}. O que vem de
 * outros contextos (preço do cardápio, ficha técnica, configuração de preparo, taxa da zona) chega
 * como valor, resolvido pela camada de aplicação.
 */
package br.edu.cesar.filafood.dominio.cupom;
