package br.edu.cesar.filafood.aplicacao.cupom;

import br.edu.cesar.filafood.dominio.fidelidade.ContaDeFidelidade.MotivoDaLiberacao;

import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeDoPedidoServicoAplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.estoque.preparo.PreparoServicoAplicacao;
import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.pedido.CancelamentoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.pedido.DesfechoDoCancelamento;
import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.pedido.Origem;
import br.edu.cesar.filafood.dominio.cupom.uso.AplicacaoDoCupom;

/**
 * Serviço de aplicação das telas Pedidos e Detalhe do pedido do gestor (F10 RN 5 e RN 6).
 *
 * <p>O cancelamento confere o estado sob bloqueio pela RN 6. No pedido em preparo, a devolução do
 * estoque é a da F1 (RN 5), que também muda o estado; no enviado, o estado muda aqui. Nos dois, o
 * uso do cupom é liberado na mesma transação.
 */
public class PedidosDaUnidadeServicoAplicacao {

    private final PedidoComCupomRepositorio pedidos;
    private final PedidoComCupomServicoAplicacao detalhes;
    private final PreparoServicoAplicacao preparo;
    private final AplicacaoDoCupom cupons;
    private final Clock relogio;
    private final FidelidadeDoPedidoServicoAplicacao fidelidade;

    public PedidosDaUnidadeServicoAplicacao(PedidoComCupomRepositorio pedidos, PedidoComCupomServicoAplicacao detalhes,
            PreparoServicoAplicacao preparo, AplicacaoDoCupom cupons, Clock relogio) {
        this(pedidos, detalhes, preparo, cupons, relogio, null);
    }

    public PedidosDaUnidadeServicoAplicacao(PedidoComCupomRepositorio pedidos, PedidoComCupomServicoAplicacao detalhes,
            PreparoServicoAplicacao preparo, AplicacaoDoCupom cupons, Clock relogio, FidelidadeDoPedidoServicoAplicacao fidelidade) {
        this.pedidos = pedidos;
        this.detalhes = detalhes;
        this.preparo = preparo;
        this.cupons = cupons;
        this.relogio = relogio;
        this.fidelidade = fidelidade;
    }

    /** Pedidos da unidade, os mais recentes primeiro, com filtro por estado e pelo dia do envio. */
    @Transactional(readOnly = true)
    public List<PedidoDaUnidade> listar(String unidadeId, Optional<EstadoDoPedido> estado, Optional<LocalDate> dia) {
        ZoneId fuso = relogio.getZone();
        return pedidos.daUnidade(unidadeId).stream()
                .filter(pedido -> estado.map(e -> e == pedido.estado()).orElse(true))
                .filter(pedido -> dia.map(d -> d.equals(LocalDate.ofInstant(pedido.enviadoEm(), fuso))).orElse(true))
                .toList();
    }

    @Transactional(readOnly = true)
    public DetalheDoPedido detalhar(String pedidoId) {
        return detalhes.detalhe(pedidoId).orElseThrow(() -> new RegraDeNegocioException("pedido não encontrado"));
    }

    /** O gestor cancela o pedido enviado ou em preparo, sempre com motivo (RN 6). */
    @Transactional
    public void cancelar(String pedidoId, String motivo) {
        EstadoDoPedido estado = pedidos.estadoParaAlterar(pedidoId)
                .orElseThrow(() -> new RegraDeNegocioException("pedido não encontrado"));
        DesfechoDoCancelamento desfecho = CancelamentoDoPedido.avaliar(estado, Origem.GESTOR, motivo);
        String motivoLimpo = motivo.strip();
        if (desfecho.devolverEstoque()) {
            preparo.cancelar(pedidoId);
            pedidos.motivarCancelamento(pedidoId, motivoLimpo);
        } else {
            pedidos.marcarCancelado(pedidoId, motivoLimpo);
        }
        if (desfecho.liberarUsoDoCupom()) {
            cupons.liberar(pedidoId, relogio.instant());
        }
        if (fidelidade != null) fidelidade.liberar(pedidoId,
                MotivoDaLiberacao.PEDIDO_CANCELADO);
    }
}
