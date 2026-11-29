package br.edu.cesar.filafood.parte2.central;

import br.edu.cesar.filafood.parte2.persistencia.ItemDoPedido;
import java.util.ArrayList;
import java.util.List;

/**
 * Converte o JSON do POST /pedidos em {@link PedidoRecebido}, com mensagens em pt-BR.
 * Os campos chegam anuláveis para que a falta de um deles vire 400, não erro de parse.
 */
final class ValidacaoDoPedido {

    /** Tamanho da coluna pedidos.id em parte2/db/001_schema.sql. */
    static final int TAMANHO_MAXIMO_DO_ID = 40;

    record PedidoJson(String id, String cliente, String regiao, List<ItemJson> itens) {}

    record ItemJson(String insumo, Integer quantidade) {}

    private ValidacaoDoPedido() {}

    static PedidoRecebido validar(PedidoJson json) throws PedidoInvalido {
        if (json == null) {
            throw new PedidoInvalido("O corpo do pedido é obrigatório.");
        }
        if (vazio(json.id())) {
            throw new PedidoInvalido("O id do pedido é obrigatório.");
        }
        if (json.id().length() > TAMANHO_MAXIMO_DO_ID) {
            throw new PedidoInvalido(
                    "O id do pedido deve ter no máximo " + TAMANHO_MAXIMO_DO_ID + " caracteres.");
        }
        if (vazio(json.cliente())) {
            throw new PedidoInvalido("O cliente é obrigatório.");
        }
        if (vazio(json.regiao())) {
            throw new PedidoInvalido("A região é obrigatória.");
        }
        if (json.itens() == null || json.itens().isEmpty()) {
            throw new PedidoInvalido("O pedido precisa ter ao menos um item.");
        }

        List<ItemDoPedido> itens = new ArrayList<>();
        for (ItemJson item : json.itens()) {
            if (item == null) {
                throw new PedidoInvalido("O item do pedido não pode ser nulo.");
            }
            try {
                // As regras do item (insumo obrigatório, quantidade > 0) são as do ItemDoPedido.
                itens.add(new ItemDoPedido(item.insumo(),
                        item.quantidade() == null ? 0 : item.quantidade()));
            } catch (IllegalArgumentException e) {
                throw new PedidoInvalido(e.getMessage());
            }
        }
        return new PedidoRecebido(json.id().strip(), json.cliente().strip(),
                Roteador.normalizar(json.regiao()), itens);
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
