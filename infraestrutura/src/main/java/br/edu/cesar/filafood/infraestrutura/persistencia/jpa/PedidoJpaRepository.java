package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface PedidoJpaRepository extends JpaRepository<PedidoJpa, UUID> {

    @EntityGraph(attributePaths = { "itens", "itens.produto" })
    @Override
    Optional<PedidoJpa> findById(UUID id);

    @EntityGraph(attributePaths = { "itens", "itens.produto" })
    List<PedidoJpa> findByUnidadeId(UUID unidadeId);

    @EntityGraph(attributePaths = { "itens", "itens.produto" })
    List<PedidoJpa> findByClienteIdOrderByCriadoEmDescIdDesc(UUID clienteId);

    @EntityGraph(attributePaths = { "itens", "itens.produto" })
    Optional<PedidoJpa> findByIdAndClienteId(UUID id, UUID clienteId);

    /** Pedidos da cozinha (F11): da unidade, nos estados pedidos e já com prazo prometido. */
    @EntityGraph(attributePaths = { "itens", "itens.produto" })
    List<PedidoJpa> findByUnidadeIdAndEstadoInAndPrazoPrometidoIsNotNull(UUID unidadeId, Collection<String> estados);

    /** Pedidos da unidade para a tela Pedidos do gestor (F10 RN 5), os mais recentes primeiro. */
    @EntityGraph(attributePaths = { "itens", "itens.produto" })
    List<PedidoJpa> findByUnidadeIdAndClienteIdIsNotNullOrderByCriadoEmDesc(UUID unidadeId);

    /** Se o cliente tem pedido fora dos estados recusado e cancelado (F10 RN 3, primeiro pedido). */
    @Query("select count(p) > 0 from PedidoJpa p where p.clienteId = :clienteId and p.id <> :exceto "
            + "and p.estado not in ('RASCUNHO', 'RECUSADO', 'CANCELADO')")
    boolean clienteTemPedidoAnterior(@Param("clienteId") UUID clienteId, @Param("exceto") UUID exceto);

    // O lock é na linha do pedido. Os itens podem ser lidos separadamente, dentro da transação.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PedidoJpa p where p.id = :id")
    Optional<PedidoJpa> bloquearPorId(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PedidoJpa p where p.id = :id and p.clienteId = :clienteId")
    Optional<PedidoJpa> bloquearDoCliente(@Param("id") UUID id, @Param("clienteId") UUID clienteId);
}
