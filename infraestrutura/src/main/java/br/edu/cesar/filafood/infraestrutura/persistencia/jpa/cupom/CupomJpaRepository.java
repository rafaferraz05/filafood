package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.cupom;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

interface CupomJpaRepository extends JpaRepository<CupomJpa, UUID> {

    Optional<CupomJpa> findByCodigo(String codigo);

    /** Segura o cupom até o fim do envio: dois pedidos não disputam a última vaga do limite. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CupomJpa c where c.codigo = :codigo")
    Optional<CupomJpa> bloquearPorCodigo(@Param("codigo") String codigo);

    List<CupomJpa> findAllByOrderByCodigoAsc();
}
