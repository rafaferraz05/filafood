package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.aplicacao.retirada.ClientesDosPedidos;
import jakarta.persistence.EntityManager;

/** Adaptador da porta {@link ClientesDosPedidos}: o nome que o cliente informou no pedido (F14 RN 2). */
@Component
class ClientesDosPedidosJpa implements ClientesDosPedidos {

    private final EntityManager em;

    ClientesDosPedidosJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<String> nomeDoCliente(String pedidoId) {
        try {
            return Optional.ofNullable(em.find(PedidoJpa.class, UUID.fromString(pedidoId)))
                    .map(PedidoJpa::nomeCliente);
        } catch (IllegalArgumentException invalido) {
            return Optional.empty();
        }
    }
}
