package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface EstacaoPreparoJpaRepository extends JpaRepository<EstacaoPreparoJpa, UUID> {

    List<EstacaoPreparoJpa> findByUnidadeIdOrderByNomeAsc(UUID unidadeId);

    Optional<EstacaoPreparoJpa> findByUnidadeIdAndNomeIgnoreCase(UUID unidadeId, String nome);
}
