package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.aplicacao.avaliacao.NomesDosProdutos;
import jakarta.persistence.EntityManager;

/** Adaptador da porta {@link NomesDosProdutos}: nome do produto no cardápio (F12 RN 5). */
@Component
class NomesDosProdutosJpa implements NomesDosProdutos {

    private final EntityManager em;

    NomesDosProdutosJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public Map<String, String> nomes(Collection<String> produtoIds) {
        List<UUID> ids = produtoIds.stream().map(NomesDosProdutosJpa::comoUuid).filter(java.util.Objects::nonNull)
                .toList();
        Map<String, String> nomes = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return nomes;
        }
        em.createQuery("select p from ProdutoJpa p where p.id in :ids", ProdutoJpa.class)
                .setParameter("ids", ids).getResultList()
                .forEach(produto -> nomes.put(produto.id().toString(), produto.nome()));
        return nomes;
    }

    private static UUID comoUuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException invalido) {
            return null;
        }
    }
}
