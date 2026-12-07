package br.edu.cesar.filafood.aplicacao.atendimento.pedido;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.atendimento.Pedido;

public interface PedidoDoClienteRepositorio {
    void registrar(Pedido pedido, BigDecimal valor, List<PedidoDoCliente.Item> itens);

    List<PedidoDoCliente> historico(UUID clienteId);

    Optional<PedidoDoCliente> porId(UUID clienteId, UUID pedidoId);

    Optional<EstadoDoPedido> estadoParaAlterar(UUID clienteId, UUID pedidoId);

    void marcarCancelado(UUID pedidoId);
}
