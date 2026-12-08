package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import br.edu.cesar.filafood.aplicacao.fidelidade.PedidoDaFidelidadeRepositorio;
import br.edu.cesar.filafood.dominio.fidelidade.OfertaDaRecompensa;

@Repository
@Transactional(propagation = Propagation.MANDATORY)
public class PedidoDaFidelidadeJpaAdapter implements PedidoDaFidelidadeRepositorio {
    private final EntityManager em;
    public PedidoDaFidelidadeJpaAdapter(EntityManager em) { this.em = em; }

    @Override public Optional<Dados> consultar(String id) {
        var pedido = em.find(PedidoJpa.class, UUID.fromString(id));
        // Pedidos antigos de seed sem cliente não criam contas artificiais.
        if (pedido == null || pedido.clienteId() == null) return Optional.empty();
        em.flush();
        String sql = "RETIRADA".equals(pedido.modalidade())
                ? "select count(*) from {h-schema}retirada where pedido_id = :id and estado = 'ENTREGUE'"
                : "select count(*) from {h-schema}entrega where pedido_id = cast(:id as uuid) and estado = 'ENTREGUE'";
        long entregues = ((Number) em.createNativeQuery(sql).setParameter("id", id).getSingleResult()).longValue();
        return Optional.of(new Dados(pedido.clienteId().toString(), pedido.valor(),
                "CONCLUIDO".equals(pedido.estado()) && entregues > 0));
    }

    @Override public void adicionarRecompensa(String id, OfertaDaRecompensa oferta) {
        var pedido = em.find(PedidoJpa.class, UUID.fromString(id));
        var produto = em.getReference(ProdutoJpa.class, UUID.fromString(oferta.produtoId()));
        // Linha separada preserva o preço pago quando o mesmo produto também foi comprado.
        String nome = oferta.nome().substring(0, Math.min(107, oferta.nome().length())) + " (recompensa)";
        var item = new ItemPedidoJpa(pedido, produto, oferta.quantidade(), nome, pedido.itens().size());
        item.gravarPreco(BigDecimal.ZERO);
        pedido.itens().add(item);
        em.persist(item);
    }
}
