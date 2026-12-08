package br.edu.cesar.filafood.dominio.cupom.pedido;

/**
 * Quem provoca uma transição do pedido (RN 5 e RN 6). Importa para o cancelamento: o cliente só
 * cancela pedido enviado, o gestor cancela o em preparo, e o concluído só é cancelado pelo desfecho
 * da entrega (F2 RN 6).
 */
public enum Origem {
    CLIENTE,
    GESTOR,
    COZINHA,
    ENTREGA
}
