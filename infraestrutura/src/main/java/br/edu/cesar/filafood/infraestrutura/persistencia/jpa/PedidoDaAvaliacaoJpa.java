package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.avaliacao.PedidoAvaliavel;
import br.edu.cesar.filafood.dominio.avaliacao.PedidoDaAvaliacao;
import jakarta.persistence.EntityManager;

/** Adaptador da porta {@link PedidoDaAvaliacao}: lê o pedido do atendimento sem alterá-lo (F12 RN 1 e RN 2). */
@Component
class PedidoDaAvaliacaoJpa implements PedidoDaAvaliacao {

    private final EntityManager em;

    PedidoDaAvaliacaoJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<PedidoAvaliavel> porId(String pedidoId) {
        UUID id;
        try {
            id = UUID.fromString(pedidoId);
        } catch (IllegalArgumentException invalido) {
            return Optional.empty();
        }
        PedidoJpa pedido = em.find(PedidoJpa.class, id);
        if (pedido == null || pedido.clienteId() == null || pedido.unidadeId() == null) {
            return Optional.empty();
        }
        return Optional.of(new PedidoAvaliavel(pedido.id().toString(), pedido.clienteId().toString(),
                pedido.unidadeId().toString(), "CONCLUIDO".equals(pedido.estado()),
                pedido.itens().stream().map(item -> item.produto().id().toString()).distinct().toList()));
    }
}
