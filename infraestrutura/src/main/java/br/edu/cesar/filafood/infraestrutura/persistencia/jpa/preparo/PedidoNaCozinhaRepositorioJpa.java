package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.preparo.fila.ItemDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.ItemPreparoJpa;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.PedidoJpa;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.PedidoJpaRepository;

/**
 * Implementação JPA da porta {@link PedidoNaCozinhaRepositorio} sobre o registro compartilhado do
 * pedido. Grava o que é da F11 (prazo prometido e itens de preparo); o estado continua sendo escrito
 * pelos fluxos donos dele: a baixa e a conclusão da F1 e os cancelamentos da F4, da F10 e da F2.
 */
@Component
class PedidoNaCozinhaRepositorioJpa implements PedidoNaCozinhaRepositorio {

    private static final List<String> ABERTOS = List.of("ENVIADO", "EM_PREPARO");

    private final PedidoJpaRepository pedidos;
    private final PreparoMapper mapeador;

    PedidoNaCozinhaRepositorioJpa(PedidoJpaRepository pedidos, PreparoMapper mapeador) {
        this.pedidos = pedidos;
        this.mapeador = mapeador;
    }

    @Override
    public void salvar(PedidoNaCozinha pedido) {
        PedidoJpa entidade = pedidos.findById(UUID.fromString(pedido.pedidoId()))
                .orElseThrow(() -> new IllegalStateException("pedido não encontrado: " + pedido.pedidoId()));
        if (entidade.itensDePreparo().isEmpty()) {
            List<ItemDePreparo> itens = pedido.itens();
            entidade.receberNaCozinha(pedido.prazoPrometido(),
                    java.util.stream.IntStream.range(0, itens.size())
                            .mapToObj(posicao -> mapeador.paraJpa(itens.get(posicao), posicao)).toList());
        } else {
            Map<UUID, ItemPreparoJpa> gravados = entidade.itensDePreparo().stream()
                    .collect(Collectors.toMap(ItemPreparoJpa::id, Function.identity()));
            for (ItemDePreparo item : pedido.itens()) {
                ItemPreparoJpa gravado = gravados.get(item.id());
                if (gravado != null && gravado.prontoEm() == null && item.isPronto()) {
                    entidade.atualizarItemDePreparo(mapeador.paraJpa(item, gravado.posicao()));
                }
            }
        }
        pedidos.save(entidade);
    }

    @Override
    public Optional<PedidoNaCozinha> porId(String pedidoId) {
        return pedidos.findById(UUID.fromString(pedidoId)).filter(pedido -> pedido.prazoPrometido() != null)
                .filter(pedido -> pedido.unidadeId() != null).map(mapeador::paraDominio);
    }

    @Override
    public List<PedidoNaCozinha> abertosDaUnidade(String unidadeId) {
        return pedidos.findByUnidadeIdAndEstadoInAndPrazoPrometidoIsNotNull(UUID.fromString(unidadeId), ABERTOS)
                .stream().filter(pedido -> !pedido.itensDePreparo().isEmpty()).map(mapeador::paraDominio).toList();
    }

    @Override
    public List<PedidoNaCozinha> concluidosDaUnidadeDesde(String unidadeId, java.time.Instant desde) {
        return pedidos.findByUnidadeIdAndEstadoInAndPrazoPrometidoIsNotNull(UUID.fromString(unidadeId),
                List.of("CONCLUIDO")).stream().filter(pedido -> !pedido.itensDePreparo().isEmpty())
                .map(mapeador::paraDominio)
                .filter(pedido -> pedido.concluidoEm().filter(em -> !em.isBefore(desde)).isPresent())
                .sorted(java.util.Comparator.comparing((PedidoNaCozinha pedido) -> pedido.concluidoEm().orElseThrow())
                        .reversed())
                .toList();
    }
}
