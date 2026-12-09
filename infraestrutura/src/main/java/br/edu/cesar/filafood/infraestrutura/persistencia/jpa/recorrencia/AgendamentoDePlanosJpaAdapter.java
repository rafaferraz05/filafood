package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.recorrencia;

import br.edu.cesar.filafood.aplicacao.recorrencia.*;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.*;

@Repository
@Transactional(propagation = Propagation.MANDATORY)
public class AgendamentoDePlanosJpaAdapter implements AgendamentoDePlanos {
    private final EntityManager em;
    public AgendamentoDePlanosJpaAdapter(EntityManager em) { this.em = em; }
    public void configurar(String planoId, EntregaDoPlano entrega) {
        em.flush();
        em.createNativeQuery("insert into recorrencia_entrega(plano_id,nome_cliente,endereco,regiao) values (:id,:nome,:endereco,:regiao)")
                .setParameter("id", planoId).setParameter("nome", entrega.nomeCliente())
                .setParameter("endereco", entrega.endereco()).setParameter("regiao", entrega.regiao()).executeUpdate();
    }
    @SuppressWarnings("unchecked")
    public Optional<Situacao> consultar(String planoId) {
        List<Object[]> linhas = em.createNativeQuery("select nome_cliente,endereco,regiao,ultimo_erro,tentativa_em,resgate_id from recorrencia_entrega where plano_id=:id")
                .setParameter("id", planoId).getResultList();
        return linhas.stream().findFirst().map(l -> new Situacao(new EntregaDoPlano((String)l[0], (String)l[1], (String)l[2]),
                (String)l[3], l[4] == null ? null : instante(l[4]), (String)l[5]));
    }
    public void definirResgate(String id, String resgate) {
        em.createNativeQuery("update recorrencia_entrega set resgate_id=:resgate where plano_id=:id")
                .setParameter("resgate", resgate).setParameter("id", id).executeUpdate();
    }
    private static Instant instante(Object valor) {
        if (valor instanceof Instant i) return i;
        if (valor instanceof java.time.OffsetDateTime d) return d.toInstant();
        return ((java.sql.Timestamp)valor).toInstant();
    }
    @SuppressWarnings("unchecked")
    public List<Referencia> candidatosDepoisDe(String id, int limite) {
        List<Object[]> linhas = em.createNativeQuery("select p.id,p.cliente_id from recorrencia_plano p join recorrencia_entrega e on e.plano_id=p.id where p.estado='ATIVO' and p.id>:id order by p.id")
                .setParameter("id", id).setMaxResults(limite).getResultList();
        return linhas.stream().map(l -> new Referencia((String)l[0], (String)l[1])).toList();
    }
    public void registrarTentativa(String id, Instant quando, String erro) {
        em.flush();
        em.createNativeQuery("update recorrencia_entrega set tentativa_em=:quando,ultimo_erro=:erro where plano_id=:id")
                .setParameter("quando", quando).setParameter("erro", erro == null ? null : erro.substring(0, Math.min(erro.length(), 500)))
                .setParameter("id", id).executeUpdate();
    }
}
