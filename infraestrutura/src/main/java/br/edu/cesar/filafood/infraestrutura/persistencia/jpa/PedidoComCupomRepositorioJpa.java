package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import br.edu.cesar.filafood.aplicacao.cupom.DetalheDoPedido;
import br.edu.cesar.filafood.aplicacao.cupom.PedidoComCupomRepositorio;
import br.edu.cesar.filafood.aplicacao.cupom.PedidoDaUnidade;
import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.pedido.Modalidade;
import br.edu.cesar.filafood.dominio.cupom.pedido.TransicaoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.total.TotalDoPedido;
import br.edu.cesar.filafood.dominio.entrega.Coordenada;

/**
 * Adaptador da porta {@link PedidoComCupomRepositorio} sobre o registro compartilhado do pedido: o
 * que a F10 acrescenta ao envio da F4 e as consultas das telas do gestor.
 */
@Repository
class PedidoComCupomRepositorioJpa implements PedidoComCupomRepositorio {

    private final PedidoJpaRepository pedidos;

    PedidoComCupomRepositorioJpa(PedidoJpaRepository pedidos) {
        this.pedidos = pedidos;
    }

    @Override
    public void registrarEnvio(String pedidoId, Modalidade modalidade, TotalDoPedido total, Optional<String> cupom,
            Map<String, BigDecimal> precoPorProduto, Optional<Coordenada> coordenada) {
        PedidoJpa pedido = pedido(pedidoId);
        pedido.registrarValores(modalidade.name(), total.subtotal(), total.desconto(), total.valorDoPedido(),
                total.taxa(), total.total(), cupom.orElse(null));
        for (ItemPedidoJpa item : pedido.itens()) {
            BigDecimal preco = precoPorProduto.get(item.produto().id().toString());
            if (preco != null) {
                item.gravarPreco(preco);
            }
        }
        coordenada.ifPresent(ponto -> pedido.localizarEntrega(
                BigDecimal.valueOf(ponto.latitude()).setScale(6, RoundingMode.HALF_UP),
                BigDecimal.valueOf(ponto.longitude()).setScale(6, RoundingMode.HALF_UP)));
        pedidos.save(pedido);
    }

    @Override
    public boolean clienteTemPedidoAnterior(String clienteId, String exceto) {
        return pedidos.clienteTemPedidoAnterior(UUID.fromString(clienteId), UUID.fromString(exceto));
    }

    @Override
    public Optional<EstadoDoPedido> estadoParaAlterar(String pedidoId) {
        return pedidos.bloquearPorId(UUID.fromString(pedidoId)).flatMap(pedido -> estado(pedido.estado()));
    }

    @Override
    public void marcarCancelado(String pedidoId, String motivo) {
        PedidoJpa pedido = pedido(pedidoId);
        pedido.mudarEstado("CANCELADO", motivo);
        pedidos.save(pedido);
    }

    @Override
    public void motivarCancelamento(String pedidoId, String motivo) {
        PedidoJpa pedido = pedido(pedidoId);
        pedido.motivarTransicao("CANCELADO", motivo);
        pedidos.save(pedido);
    }

    @Override
    public List<PedidoDaUnidade> daUnidade(String unidadeId) {
        return pedidos.findByUnidadeIdAndClienteIdIsNotNullOrderByCriadoEmDesc(UUID.fromString(unidadeId)).stream()
                .flatMap(pedido -> estado(pedido.estado()).map(estado -> new PedidoDaUnidade(pedido.id().toString(),
                        pedido.nomeCliente(), modalidade(pedido), pedido.total() == null ? pedido.valor() : pedido.total(),
                        estado, pedido.entrouEm("ENVIADO").orElse(pedido.criadoEm()),
                        Optional.ofNullable(pedido.cupomCodigo()))).stream())
                .toList();
    }

    @Override
    public Optional<DetalheDoPedido> detalhe(String pedidoId) {
        return pedidos.findById(UUID.fromString(pedidoId)).flatMap(pedido -> estado(pedido.estado()).map(estado -> {
            List<DetalheDoPedido.Item> itens = pedido.itens().stream()
                    .sorted(Comparator.comparingInt(ItemPedidoJpa::posicaoOuZero))
                    .map(item -> new DetalheDoPedido.Item(item.nomeObservado(), item.quantidade(),
                            Optional.ofNullable(item.precoUnitario())))
                    .toList();
            Optional<TotalDoPedido> valores = pedido.subtotal() == null ? Optional.empty()
                    : Optional.of(new TotalDoPedido(pedido.subtotal(), pedido.desconto(), pedido.valor(),
                            pedido.taxaEstimada(), pedido.total()));
            List<TransicaoDoPedido> historico = pedido.transicoes().stream()
                    .flatMap(transicao -> estado(transicao.estado())
                            .map(e -> new TransicaoDoPedido(e, transicao.em(), transicao.motivo())).stream())
                    .toList();
            return new DetalheDoPedido(pedido.id().toString(),
                    pedido.unidadeId() == null ? "" : pedido.unidadeId().toString(),
                    pedido.clienteId() == null ? "" : pedido.clienteId().toString(),
                    pedido.nomeCliente() == null ? "" : pedido.nomeCliente(), modalidade(pedido),
                    pedido.endereco() == null ? "" : pedido.endereco(), itens, valores,
                    Optional.ofNullable(pedido.cupomCodigo()), estado, historico,
                    Optional.ofNullable(pedido.prazoPrometido()), pedido.motivo(), Optional.empty(),
                    pedido.enderecoLatitude() != null && pedido.enderecoLongitude() != null);
        }));
    }

    private PedidoJpa pedido(String pedidoId) {
        return pedidos.findById(UUID.fromString(pedidoId))
                .orElseThrow(() -> new RegraDeNegocioException("pedido não encontrado"));
    }

    private static String modalidade(PedidoJpa pedido) {
        return "RETIRADA".equals(pedido.modalidade()) ? Modalidade.RETIRADA.rotulo() : Modalidade.ENTREGA.rotulo();
    }

    private static Optional<EstadoDoPedido> estado(String estado) {
        return "RASCUNHO".equals(estado) ? Optional.empty() : Optional.of(EstadoDoPedido.valueOf(estado));
    }
}
