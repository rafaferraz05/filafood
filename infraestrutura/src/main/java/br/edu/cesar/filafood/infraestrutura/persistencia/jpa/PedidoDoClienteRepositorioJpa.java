package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoDoCliente;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoDoClienteRepositorio;
import br.edu.cesar.filafood.dominio.atendimento.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import jakarta.persistence.EntityManager;

@Repository
class PedidoDoClienteRepositorioJpa implements PedidoDoClienteRepositorio {

    private final EntityManager em;
    private final PedidoJpaRepository pedidos;

    PedidoDoClienteRepositorioJpa(EntityManager em, PedidoJpaRepository pedidos) {
        this.em = em;
        this.pedidos = pedidos;
    }

    @Override
    public void registrar(Pedido pedido, BigDecimal valor, List<PedidoDoCliente.Item> itens) {
        PedidoJpa entidade = new PedidoJpa(pedido, valor);
        int posicao = 0;
        for (PedidoDoCliente.Item item : itens) {
            ProdutoJpa produto = em.getReference(ProdutoJpa.class, UUID.fromString(item.produtoId()));
            entidade.itens().add(new ItemPedidoJpa(entidade, produto, item.quantidade(), item.nome(), posicao++));
        }
        em.persist(entidade);
    }

    @Override
    public List<PedidoDoCliente> historico(UUID clienteId) {
        return pedidos.findByClienteIdOrderByCriadoEmDescIdDesc(clienteId).stream().map(this::resumo).toList();
    }

    @Override
    public Optional<PedidoDoCliente> porId(UUID clienteId, UUID pedidoId) {
        return pedidos.findByIdAndClienteId(pedidoId, clienteId).map(this::resumo);
    }

    @Override
    public Optional<EstadoDoPedido> estadoParaAlterar(UUID clienteId, UUID pedidoId) {
        return pedidos.bloquearDoCliente(pedidoId, clienteId).map(pedido -> EstadoDoPedido.valueOf(pedido.estado()));
    }

    @Override
    public void marcarCancelado(UUID pedidoId) {
        em.getReference(PedidoJpa.class, pedidoId).mudarEstado(EstadoDoPedido.CANCELADO.name());
    }

    private PedidoDoCliente resumo(PedidoJpa pedido) {
        List<PedidoDoCliente.Item> itens = pedido.itens().stream()
                .sorted(Comparator.comparing(ItemPedidoJpa::posicao, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(item -> new PedidoDoCliente.Item(item.produto().id().toString(),
                        item.nomeProduto() == null ? item.produto().nome() : item.nomeProduto(), item.quantidade()))
                .toList();
        return new PedidoDoCliente(pedido.id(), pedido.unidadeId(), pedido.nomeCliente(), pedido.endereco(),
                pedido.regiaoEntrega(), EstadoDoPedido.valueOf(pedido.estado()), pedido.motivoRecusa(), itens);
    }
}
