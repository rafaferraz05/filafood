package br.edu.cesar.filafood.dominio.preparo.fila;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Porta de persistência do pedido como a cozinha o acompanha: prazo, itens de preparo e estado. */
public interface PedidoNaCozinhaRepositorio {

    void salvar(PedidoNaCozinha pedido);

    Optional<PedidoNaCozinha> porId(String pedidoId);

    /** Pedidos enviados ou em preparo da unidade: os que formam a fila e a carga das estações. */
    List<PedidoNaCozinha> abertosDaUnidade(String unidadeId);

    /** Pedidos da unidade concluídos a partir do instante: a conclusão real comparada ao prazo (RN 6). */
    List<PedidoNaCozinha> concluidosDaUnidadeDesde(String unidadeId, Instant desde);
}
