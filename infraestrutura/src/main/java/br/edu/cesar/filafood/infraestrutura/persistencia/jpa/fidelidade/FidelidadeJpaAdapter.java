package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.fidelidade;

import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.fidelidade.*;
import jakarta.persistence.*;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(propagation = Propagation.MANDATORY)
public class FidelidadeJpaAdapter implements FidelidadeRepositorioAplicacao {
    private final EntityManager em;
    public FidelidadeJpaAdapter(EntityManager em) { this.em = em; }
    @Override public Optional<ContaDeFidelidade> consultarConta(String cliente) {
        return Optional.ofNullable(em.find(ContaDeFidelidadeJpa.class, cliente)).map(FidelidadeMapper::paraDominio);
    }
    @Override public ContaDeFidelidade bloquearOuCriarConta(String cliente) {
        if (cliente == null || cliente.isBlank()) throw new IllegalArgumentException("cliente obrigatório");
        // UPSERT PostgreSQL evita corrida no primeiro crédito, quando ainda não existe linha para bloquear.
        // {h-schema} é expandido pelo Hibernate, inclusive no schema isolado dos testes.
        em.createNativeQuery("INSERT INTO {h-schema}fidelidade_conta (cliente_id, saldo, versao) VALUES (:cliente, 0, 0) ON CONFLICT (cliente_id) DO NOTHING")
                .setParameter("cliente", cliente).executeUpdate();
        var j = em.find(ContaDeFidelidadeJpa.class, cliente);
        // A integração pode ter consultado a conta antes do lock. Releia a versão confirmada
        // por outra transação; find com lock não descarta o primeiro nível de cache do JPA.
        em.refresh(j, LockModeType.PESSIMISTIC_WRITE);
        return FidelidadeMapper.paraDominio(j);
    }
    @Override public void atualizarConta(ContaDeFidelidade c) {
        var j = em.find(ContaDeFidelidadeJpa.class, c.clienteId()); exigirLock(j); FidelidadeMapper.atualizar(j, c);
    }
    @Override public void inserirRecompensa(Recompensa r) { em.persist(FidelidadeMapper.paraJpa(r)); }
    @Override public Optional<Recompensa> bloquearRecompensa(String id) {
        return Optional.ofNullable(em.find(RecompensaJpa.class, id, LockModeType.PESSIMISTIC_WRITE)).map(FidelidadeMapper::paraDominio);
    }
    @Override public void atualizarRecompensa(Recompensa r) {
        var j = em.find(RecompensaJpa.class, r.oferta().recompensaId()); exigirLock(j); FidelidadeMapper.atualizar(j, r);
    }
    @Override public List<Recompensa> listarRecompensasAtivas() {
        return em.createQuery("select r from RecompensaJpa r where r.estado = 'ATIVA' order by r.nome, r.id", RecompensaJpa.class)
                .getResultList().stream().map(FidelidadeMapper::paraDominio).toList();
    }
    @Override public List<Recompensa> listarRecompensasNaoExcluidas() {
        return em.createQuery("select r from RecompensaJpa r where r.estado <> 'EXCLUIDA' order by r.nome, r.id", RecompensaJpa.class)
                .getResultList().stream().map(FidelidadeMapper::paraDominio).toList();
    }
    private void exigirLock(Object entidade) {
        var modo = entidade == null ? LockModeType.NONE : em.getLockMode(entidade);
        // Após atualizar/flush da entidade versionada, Hibernate pode elevar o modo.
        if (modo != LockModeType.PESSIMISTIC_WRITE && modo != LockModeType.PESSIMISTIC_FORCE_INCREMENT)
            throw new IllegalStateException("a raiz deve ser bloqueada na mesma transação antes da alteração");
    }
}
