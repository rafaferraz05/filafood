package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.avaliacao;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import br.edu.cesar.filafood.dominio.avaliacao.Avaliacao;
import br.edu.cesar.filafood.dominio.avaliacao.AvaliacaoRepositorio;
import jakarta.persistence.EntityManager;

/** Implementação JPA da porta {@link AvaliacaoRepositorio}. */
@Repository
class AvaliacaoRepositorioJpa implements AvaliacaoRepositorio {

    private final EntityManager em;

    AvaliacaoRepositorioJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<Avaliacao> porPedido(String pedidoId) {
        return Optional.ofNullable(em.createQuery("""
                select a from AvaliacaoJpa a where a.pedidoId = :pedido
                """, AvaliacaoJpa.class).setParameter("pedido", pedidoId).getSingleResultOrNull())
                .map(AvaliacaoJpa::paraDominio);
    }

    @Override
    public List<Avaliacao> daUnidade(String unidadeId) {
        return em.createQuery("""
                select a from AvaliacaoJpa a where a.unidadeId = :unidade order by a.registradaEm desc, a.id
                """, AvaliacaoJpa.class).setParameter("unidade", unidadeId)
                .getResultList().stream().map(AvaliacaoJpa::paraDominio).toList();
    }

    @Override
    public List<Avaliacao> daUnidadeComProduto(String unidadeId, String produtoId) {
        return em.createQuery("""
                select a from AvaliacaoJpa a where a.unidadeId = :unidade and :produto member of a.produtos
                order by a.registradaEm desc, a.id
                """, AvaliacaoJpa.class).setParameter("unidade", unidadeId).setParameter("produto", produtoId)
                .getResultList().stream().map(AvaliacaoJpa::paraDominio).toList();
    }

    @Override
    public void salvar(Avaliacao avaliacao) {
        em.persist(new AvaliacaoJpa(avaliacao));
    }
}
