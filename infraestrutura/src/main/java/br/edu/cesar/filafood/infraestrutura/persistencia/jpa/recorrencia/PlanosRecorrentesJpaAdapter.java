package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.recorrencia;

import br.edu.cesar.filafood.aplicacao.recorrencia.PlanosRecorrentesRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.recorrencia.PlanoRecorrente;
import jakarta.persistence.*;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(propagation = Propagation.MANDATORY)
public class PlanosRecorrentesJpaAdapter implements PlanosRecorrentesRepositorioAplicacao {
    private final EntityManager em;
    public PlanosRecorrentesJpaAdapter(EntityManager em) { this.em = em; }
    @Override public void inserir(PlanoRecorrente p) { em.persist(PlanoRecorrenteMapper.paraJpa(p)); }
    @Override public Optional<PlanoRecorrente> buscarDoCliente(String id, String cliente) {
        return consulta(id, cliente, false).map(PlanoRecorrenteMapper::paraDominio);
    }
    @Override public Optional<PlanoRecorrente> bloquearDoCliente(String id, String cliente) {
        return consulta(id, cliente, true).map(PlanoRecorrenteMapper::paraDominio);
    }
    private Optional<PlanoRecorrenteJpa> consulta(String id, String cliente, boolean bloquear) {
        var q = em.createQuery("select p from PlanoRecorrenteJpa p where p.id = :id and p.clienteId = :cliente", PlanoRecorrenteJpa.class)
                .setParameter("id", id).setParameter("cliente", cliente);
        if (bloquear) q.setLockMode(LockModeType.PESSIMISTIC_WRITE);
        var encontrados = q.getResultList();
        if (encontrados.isEmpty()) return Optional.empty();
        if (bloquear) em.refresh(encontrados.getFirst(), LockModeType.PESSIMISTIC_WRITE);
        return Optional.of(encontrados.getFirst());
    }
    @Override public List<PlanoRecorrente> listarDoCliente(String cliente) {
        return em.createQuery("select p from PlanoRecorrenteJpa p where p.clienteId = :cliente order by p.nome, p.id", PlanoRecorrenteJpa.class)
                .setParameter("cliente", cliente).getResultList().stream().map(PlanoRecorrenteMapper::paraDominio).toList();
    }
    @Override public void atualizar(PlanoRecorrente p) {
        var j = em.find(PlanoRecorrenteJpa.class, p.id());
        if (j == null || (em.getLockMode(j) != LockModeType.PESSIMISTIC_WRITE && em.getLockMode(j) != LockModeType.PESSIMISTIC_FORCE_INCREMENT))
            throw new IllegalStateException("o plano deve ser bloqueado na mesma transação antes da alteração");
        PlanoRecorrenteMapper.atualizar(j, p);
    }
}
