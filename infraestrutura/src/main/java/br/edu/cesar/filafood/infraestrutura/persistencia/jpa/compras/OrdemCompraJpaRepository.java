package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.compras;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface OrdemCompraJpaRepository extends JpaRepository<OrdemCompraJpa, UUID> {

    /** Leitura para alterar: bloqueia a linha da ordem até o fim da transação (recebimentos simultâneos). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrdemCompraJpa o where o.id = :id")
    Optional<OrdemCompraJpa> findParaAlterarById(@Param("id") UUID id);

    List<OrdemCompraJpa> findByUnidadeIdOrderByCriadaEmDesc(UUID unidadeId);

    boolean existsByFornecedorIdAndEstadoIn(UUID fornecedorId, Collection<String> estados);
}
