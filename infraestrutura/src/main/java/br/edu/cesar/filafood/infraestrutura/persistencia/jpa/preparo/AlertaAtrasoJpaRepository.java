package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface AlertaAtrasoJpaRepository extends JpaRepository<AlertaAtrasoJpa, UUID> {

    boolean existsByPedidoId(UUID pedidoId);

    List<AlertaAtrasoJpa> findByUnidadeIdOrderByRegistradoEmDesc(UUID unidadeId);
}
