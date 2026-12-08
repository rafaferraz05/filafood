package br.edu.cesar.filafood.aplicacao.cupom;

import java.util.List;

import br.edu.cesar.filafood.dominio.cupom.pedido.ItemSolicitado;
import br.edu.cesar.filafood.dominio.cupom.pedido.Modalidade;

/**
 * O que a F10 lê do rascunho da F4 para simular e enviar o pedido: unidade, cliente, modalidade,
 * região de entrega, itens e o código do cupom, vazio quando não há cupom.
 *
 * @param pedidoId id do rascunho, que vira o id do pedido no envio
 */
public record RascunhoComCupom(String pedidoId, String clienteId, String unidadeId, Modalidade modalidade,
        String regiao, List<ItemSolicitado> itens, String codigoDoCupom) {

    public RascunhoComCupom {
        itens = List.copyOf(itens);
        regiao = regiao == null ? "" : regiao;
        codigoDoCupom = codigoDoCupom == null ? "" : codigoDoCupom.strip();
    }

    public boolean temCupom() {
        return !codigoDoCupom.isEmpty();
    }
}
