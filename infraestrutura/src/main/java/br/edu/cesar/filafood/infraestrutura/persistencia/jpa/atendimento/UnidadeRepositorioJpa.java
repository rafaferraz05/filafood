package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.atendimento;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.Unidade;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Tuple;

@Repository
class UnidadeRepositorioJpa implements UnidadeRepositorioAplicacao {

    private final EntityManager em;

    UnidadeRepositorioJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public List<Unidade> listar() {
        return em.createQuery("select u from UnidadeJpa u where not u.excluida order by lower(u.nome), u.id",
                UnidadeJpa.class).getResultList().stream().map(UnidadeJpa::paraDominio).toList();
    }

    @Override
    public List<Unidade> listarParaHistorico() {
        return em.createQuery("select u from UnidadeJpa u order by lower(u.nome), u.id", UnidadeJpa.class)
                .getResultList().stream().map(UnidadeJpa::paraDominio).toList();
    }

    @Override
    public Optional<Unidade> porId(UUID id) {
        return Optional.ofNullable(em.find(UnidadeJpa.class, id))
                .filter(unidade -> !unidade.excluida()).map(UnidadeJpa::paraDominio);
    }

    @Override
    public Optional<Unidade> porIdParaAlterar(UUID id) {
        return Optional.ofNullable(em.find(UnidadeJpa.class, id, LockModeType.PESSIMISTIC_WRITE))
                .filter(unidade -> !unidade.excluida()).map(UnidadeJpa::paraDominio);
    }

    @Override
    public List<Unidade> disponiveisParaEnvio(String regiao) {
        // A primeira consulta lê apenas valores, para a releitura com lock observar uma pausa concorrente.
        return em.createQuery("""
                select u.id as id, u.regiao as regiao, adicional as adicional from UnidadeJpa u
                left join u.regioesAdicionais adicional
                where not u.excluida and u.ativa = true and u.recebendoPedidos = true order by u.id
                """, Tuple.class).getResultList().stream()
                .filter(linha -> regiao.equalsIgnoreCase(linha.get("regiao", String.class))
                        || regiao.equalsIgnoreCase(linha.get("adicional", String.class)))
                .map(linha -> linha.get("id", UUID.class)).distinct()
                .map(this::porIdParaAlterar)
                .flatMap(Optional::stream)
                .filter(unidade -> unidade.atende(regiao))
                .toList();
    }

    @Override
    public boolean temPedidosNaFila(UUID id) {
        return Boolean.TRUE.equals(em.createNativeQuery("""
                select exists (
                    select 1 from pedido
                    where unidade_id = :id and estado in ('ENVIADO', 'EM_PREPARO')
                ) or exists (
                    select 1 from entrega
                    where unidade_id = :id and estado in ('AGUARDANDO', 'DESPACHADA', 'EM_ROTA')
                ) or exists (
                    select 1 from retirada
                    where unidade_id = :idTexto and estado = 'AGUARDANDO_RETIRADA'
                )
                """).setParameter("id", id).setParameter("idTexto", id.toString()).getSingleResult());
    }

    @Override
    public void excluir(UUID id) {
        em.find(UnidadeJpa.class, id).excluir();
    }

    @Override
    public void salvar(Unidade unidade) {
        em.merge(new UnidadeJpa(unidade));
    }
}
