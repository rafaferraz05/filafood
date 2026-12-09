package br.edu.cesar.filafood.aplicacao.fidelidade;

import java.math.BigDecimal;
import java.util.Optional;
import br.edu.cesar.filafood.dominio.fidelidade.OfertaDaRecompensa;

/** Fatos do pedido compartilhado. Valores e identidade nunca vêm do formulário da fidelidade. */
public interface PedidoDaFidelidadeRepositorio {
    record Dados(String clienteId, BigDecimal valorProdutosPagos, boolean entregue) {}
    Optional<Dados> consultar(String pedidoId);
    void adicionarRecompensa(String pedidoId, OfertaDaRecompensa oferta);
}
