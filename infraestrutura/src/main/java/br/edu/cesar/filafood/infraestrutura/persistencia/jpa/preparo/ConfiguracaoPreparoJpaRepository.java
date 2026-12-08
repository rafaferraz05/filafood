package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface ConfiguracaoPreparoJpaRepository extends JpaRepository<ConfiguracaoPreparoJpa, ConfiguracaoPreparoJpa.Chave> {

    List<ConfiguracaoPreparoJpa> findByUnidadeId(UUID unidadeId);
}
