package br.edu.cesar.filafood.dominio.retirada;

/**
 * Situação da retirada. "Não retirado" não é estado: é uma sinalização calculada pelo prazo
 * (RN 4), e o pedido sinalizado continua aguardando retirada e pode ser entregue.
 */
public enum EstadoDaRetirada {
    AGUARDANDO_PREPARO, AGUARDANDO_RETIRADA, ENTREGUE, REMOVIDA
}
