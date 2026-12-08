package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.cupom;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface UsoCupomJpaRepository extends JpaRepository<UsoCupomJpa, UUID> {

    Optional<UsoCupomJpa> findByPedidoId(UUID pedidoId);

    long countByCupomIdAndLiberadoEmIsNull(UUID cupomId);

    long countByCupomIdAndClienteIdAndLiberadoEmIsNull(UUID cupomId, UUID clienteId);
}
