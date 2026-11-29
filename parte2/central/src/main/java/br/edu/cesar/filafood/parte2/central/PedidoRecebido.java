package br.edu.cesar.filafood.parte2.central;

import br.edu.cesar.filafood.parte2.persistencia.ItemDoPedido;
import java.util.List;

/**
 * Pedido já validado pela central, com a região normalizada. É o conteúdo da mensagem
 * publicada para o restaurante: o consumidor precisa dos itens para baixar o estoque.
 */
public record PedidoRecebido(String id, String cliente, String regiao, List<ItemDoPedido> itens) {

    public PedidoRecebido {
        itens = List.copyOf(itens);
    }
}
