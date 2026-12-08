/**
 * Contexto da cozinha (F11): estações de preparo (RN 1), configuração de preparo do produto (RN 2),
 * prazo prometido (RN 3), ordem da fila de preparo (RN 4), início e conclusão do preparo (RN 5) e
 * atraso com alerta ao gestor (RN 6).
 *
 * <p>Domínio puro: não depende de Spring, JPA, Vaadin nem de outro {@code dominio-*}. A baixa do
 * estoque (F1 RN 4) chega como uma função que devolve o motivo da recusa, quando houver.
 */
package br.edu.cesar.filafood.dominio.preparo;
