package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.vendas.ItemVendido;
import br.edu.cesar.filafood.dominio.vendas.Modalidade;
import br.edu.cesar.filafood.dominio.vendas.PedidoContado;
import br.edu.cesar.filafood.dominio.vendas.PedidosContados;
import jakarta.persistence.EntityManager;

/**
 * Adaptador da porta {@link PedidosContados}: pedidos concluídos da unidade, pelo dia em que
 * entraram em concluído (F13 RN 2). Só lê; o pedido que saiu de concluído (por exemplo, cancelado
 * depois) deixa de estar no estado e não entra. O dia é o da unidade, em Recife.
 */
@Component
class PedidosContadosJpa implements PedidosContados {

    private static final ZoneId FUSO_DA_UNIDADE = ZoneId.of("America/Recife");

    private final EntityManager em;

    PedidosContadosJpa(EntityManager em) {
        this.em = em;
    }

    @Override
    public List<PedidoContado> concluidosDaUnidade(String unidadeId, LocalDate inicio, LocalDate fim,
            Modalidade modalidade) {
        List<PedidoJpa> concluidos = em.createQuery("""
                select distinct p from PedidoJpa p left join fetch p.itens
                where p.unidadeId = :unidade and p.estado = 'CONCLUIDO' and p.clienteId is not null
                """, PedidoJpa.class).setParameter("unidade", UUID.fromString(unidadeId)).getResultList();
        return concluidos.stream()
                .filter(pedido -> modalidade == Modalidade.TODAS || pedido.modalidade().equals(modalidade.name()))
                .map(pedido -> contado(pedido, diaDaConclusao(pedido)))
                .filter(contado -> !contado.conclusao().isBefore(inicio) && !contado.conclusao().isAfter(fim))
                .toList();
    }

    private static LocalDate diaDaConclusao(PedidoJpa pedido) {
        return pedido.entrouEm("CONCLUIDO").or(() -> java.util.Optional.ofNullable(pedido.criadoEm()))
                .map(instante -> instante.atZone(FUSO_DA_UNIDADE).toLocalDate())
                .orElse(LocalDate.MIN);
    }

    private static PedidoContado contado(PedidoJpa pedido, LocalDate conclusao) {
        List<ItemVendido> itens = pedido.itens().stream()
                .map(item -> new ItemVendido(item.produto().id().toString(), item.nomeObservado(),
                        item.quantidade(),
                        item.precoUnitario() != null ? item.precoUnitario() : item.produto().preco()))
                .toList();
        BigDecimal desconto = pedido.desconto() == null ? BigDecimal.ZERO : pedido.desconto();
        return new PedidoContado(pedido.id().toString(), conclusao, Modalidade.valueOf(pedido.modalidade()),
                desconto, itens);
    }
}
