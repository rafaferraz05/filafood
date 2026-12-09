package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.retirada;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import br.edu.cesar.filafood.dominio.retirada.Retirada;
import br.edu.cesar.filafood.dominio.retirada.RetiradaRepositorio;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;

/**
 * Implementação JPA da porta {@link RetiradaRepositorio}. O banco impede senha repetida na unidade e
 * no dia: se dois pedidos pedirem a mesma senha ao mesmo tempo, um deles falha e é refeito.
 */
@Repository
class RetiradaRepositorioJpa implements RetiradaRepositorio {

    private final EntityManager em;

    RetiradaRepositorioJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<Retirada> porPedido(String pedidoId) {
        return Optional.ofNullable(consultaPorPedido(pedidoId).getSingleResultOrNull())
                .map(RetiradaJpa::paraDominio);
    }

    @Override
    public Optional<Retirada> porPedidoParaAlterar(String pedidoId) {
        return Optional.ofNullable(consultaPorPedido(pedidoId).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getSingleResultOrNull()).map(RetiradaJpa::paraDominio);
    }

    private TypedQuery<RetiradaJpa> consultaPorPedido(String pedidoId) {
        return em.createQuery("""
                select r from RetiradaJpa r where r.pedidoId = :pedido
                """, RetiradaJpa.class).setParameter("pedido", pedidoId);
    }

    @Override
    public List<Retirada> aguardandoDaUnidade(String unidadeId) {
        return consultaDosQueAguardam(unidadeId).getResultList().stream().map(RetiradaJpa::paraDominio).toList();
    }

    @Override
    public List<Retirada> aguardandoDaUnidadeParaAlterar(String unidadeId) {
        return consultaDosQueAguardam(unidadeId).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList().stream().map(RetiradaJpa::paraDominio).toList();
    }

    private TypedQuery<RetiradaJpa> consultaDosQueAguardam(String unidadeId) {
        return em.createQuery("""
                select r from RetiradaJpa r where r.unidadeId = :unidade and r.estado = 'AGUARDANDO_RETIRADA'
                order by r.concluidoEm, r.senha
                """, RetiradaJpa.class).setParameter("unidade", unidadeId);
    }

    @Override
    public int ultimaSenhaDoDia(String unidadeId, LocalDate dia) {
        return em.createQuery("""
                select coalesce(max(r.senha), 0) from RetiradaJpa r where r.unidadeId = :unidade and r.dia = :dia
                """, Integer.class).setParameter("unidade", unidadeId).setParameter("dia", dia)
                .getSingleResult();
    }

    @Override
    public void salvar(Retirada retirada) {
        RetiradaJpa existente = em.find(RetiradaJpa.class, retirada.getId().toString());
        if (existente == null) {
            em.persist(new RetiradaJpa(retirada));
        } else {
            existente.atualizar(retirada);
        }
    }
}
