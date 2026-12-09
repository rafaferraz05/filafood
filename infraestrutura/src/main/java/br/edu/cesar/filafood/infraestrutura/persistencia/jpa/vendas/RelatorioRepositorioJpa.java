package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.vendas;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import br.edu.cesar.filafood.dominio.vendas.RelatorioDeVendas;
import br.edu.cesar.filafood.dominio.vendas.RelatorioId;
import br.edu.cesar.filafood.dominio.vendas.RelatorioRepositorio;
import jakarta.persistence.EntityManager;

/** Implementação JPA da porta {@link RelatorioRepositorio}. */
@Repository
class RelatorioRepositorioJpa implements RelatorioRepositorio {

    private final EntityManager em;

    RelatorioRepositorioJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<RelatorioDeVendas> porId(RelatorioId id) {
        return Optional.ofNullable(em.find(RelatorioVendasJpa.class, id.toString()))
                .map(RelatorioVendasJpa::paraDominio);
    }

    @Override
    public List<RelatorioDeVendas> daUnidade(String unidadeId) {
        return em.createQuery("""
                select r from RelatorioVendasJpa r where r.unidadeId = :unidade order by r.salvoEm desc, r.id
                """, RelatorioVendasJpa.class).setParameter("unidade", unidadeId)
                .getResultList().stream().map(RelatorioVendasJpa::paraDominio).toList();
    }

    @Override
    public boolean existeComNome(String unidadeId, String nome) {
        return em.createQuery("""
                select count(r) from RelatorioVendasJpa r where r.unidadeId = :unidade and lower(r.nome) = :nome
                """, Long.class).setParameter("unidade", unidadeId).setParameter("nome", nome.toLowerCase())
                .getSingleResult() > 0;
    }

    @Override
    public void salvar(RelatorioDeVendas relatorio) {
        em.persist(new RelatorioVendasJpa(relatorio));
    }

    @Override
    public void excluir(RelatorioId id) {
        RelatorioVendasJpa entidade = em.find(RelatorioVendasJpa.class, id.toString());
        if (entidade != null) {
            em.remove(entidade);
        }
    }
}
