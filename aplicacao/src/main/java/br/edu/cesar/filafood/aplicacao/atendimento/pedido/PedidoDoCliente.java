package br.edu.cesar.filafood.aplicacao.atendimento.pedido;

import java.util.List;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.EstadoDoPedido;

public record PedidoDoCliente(UUID id, UUID unidadeId, String nome, String endereco, String regiao,
        EstadoDoPedido estado, String motivoRecusa, List<Item> itens) {

    public PedidoDoCliente {
        itens = List.copyOf(itens);
    }

    public record Item(String produtoId, String nome, int quantidade) {
    }
}
