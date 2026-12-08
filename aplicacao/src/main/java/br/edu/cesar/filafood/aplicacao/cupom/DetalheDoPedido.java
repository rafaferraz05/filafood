package br.edu.cesar.filafood.aplicacao.cupom;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.pedido.TransicaoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.total.TotalDoPedido;

/**
 * Detalhe do pedido (F10 RN 4 e RN 5): itens com o preço gravado, cupom, valores, histórico de
 * estados com data e hora e o prazo prometido pela cozinha (F11 RN 3). O total final, quando a
 * entrega já foi despachada, usa a taxa gravada pela F2.
 */
public record DetalheDoPedido(String pedidoId, String unidadeId, String clienteId, String cliente, String modalidade,
        String endereco, List<Item> itens, Optional<TotalDoPedido> valores, Optional<String> cupom,
        EstadoDoPedido estado, List<TransicaoDoPedido> historico, Optional<Instant> prazoPrometido, String motivo,
        Optional<BigDecimal> taxaDoDespacho, boolean entregaLocalizada) {

    public DetalheDoPedido {
        itens = List.copyOf(itens);
        historico = List.copyOf(historico);
    }

    public record Item(String nome, int quantidade, Optional<BigDecimal> precoUnitario) {
    }

    public DetalheDoPedido comTaxaDoDespacho(Optional<BigDecimal> taxa) {
        return new DetalheDoPedido(pedidoId, unidadeId, clienteId, cliente, modalidade, endereco, itens, valores, cupom,
                estado, historico, prazoPrometido, motivo, taxa, entregaLocalizada);
    }

    /** Total final: o mesmo valor do pedido com a taxa do despacho, quando ela já existe. */
    public Optional<TotalDoPedido> totalFinal() {
        return valores.flatMap(total -> taxaDoDespacho.map(total::comTaxaDoDespacho));
    }
}
