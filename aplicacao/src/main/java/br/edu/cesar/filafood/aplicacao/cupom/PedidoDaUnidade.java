package br.edu.cesar.filafood.aplicacao.cupom;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;

/** Linha da tela Pedidos do gestor (F10 RN 5): número, cliente, total, estado e hora do envio. */
public record PedidoDaUnidade(String pedidoId, String cliente, String modalidade, BigDecimal total,
        EstadoDoPedido estado, Instant enviadoEm, Optional<String> cupom) {
}
