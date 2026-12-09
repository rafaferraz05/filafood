package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.vendas;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import br.edu.cesar.filafood.dominio.vendas.ConfiguracaoDoRelatorio;
import br.edu.cesar.filafood.dominio.vendas.ConfiguracaoDoRelatorioRepositorio;
import jakarta.persistence.EntityManager;

/** Implementação JPA da porta {@link ConfiguracaoDoRelatorioRepositorio}. */
@Repository
class ConfiguracaoDoRelatorioRepositorioJpa implements ConfiguracaoDoRelatorioRepositorio {

    private final EntityManager em;

    ConfiguracaoDoRelatorioRepositorioJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<ConfiguracaoDoRelatorio> daUnidade(String unidadeId) {
        return Optional.ofNullable(em.find(ConfiguracaoDoRelatorioJpa.class, unidadeId))
                .map(ConfiguracaoDoRelatorioJpa::paraDominio);
    }

    @Override
    public void salvar(ConfiguracaoDoRelatorio configuracao) {
        ConfiguracaoDoRelatorioJpa existente = em.find(ConfiguracaoDoRelatorioJpa.class,
                configuracao.unidadeId());
        if (existente == null) {
            em.persist(new ConfiguracaoDoRelatorioJpa(configuracao));
        } else {
            existente.atualizar(configuracao);
        }
    }
}
