package br.edu.cesar.filafood.aplicacao.cupom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.edu.cesar.filafood.aplicacao.estoque.preparo.PreparoServicoAplicacao;
import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomRepositorio;
import br.edu.cesar.filafood.dominio.cupom.cupom.DadosDoCupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.TipoDeCupom;
import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.pedido.Modalidade;
import br.edu.cesar.filafood.dominio.cupom.total.TotalDoPedido;
import br.edu.cesar.filafood.dominio.cupom.uso.AplicacaoDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.PedidoParaCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupomRepositorio;
import br.edu.cesar.filafood.dominio.entrega.Coordenada;

/**
 * Cancelamento pelo gestor (F10 RN 6) com a F1 trocada por um dublê: o enviado é cancelado no
 * registro, o em preparo passa pela devolução da F1, e os dois liberam o uso do cupom; o concluído é
 * recusado e mantém o uso.
 */
class PedidosDaUnidadeServicoAplicacaoTest {

    private static final String UNIDADE = "unidade-1";
    private static final LocalDate HOJE = LocalDate.of(2026, 10, 20);
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-10-20T22:00:00Z"), ZoneId.of("America/Recife"));

    private Pedidos pedidos;
    private Usos usos;
    private Devolucao preparo;
    private PedidosDaUnidadeServicoAplicacao servico;

    @BeforeEach
    void montar() {
        pedidos = new Pedidos();
        usos = new Usos();
        preparo = new Devolucao();
        Cupons cupons = new Cupons();
        cupons.salvar(new Cupom(CupomId.novo(), new DadosDoCupom("FILA10", TipoDeCupom.VALOR_FIXO, new BigDecimal("10.00"),
                HOJE.minusDays(1), HOJE.plusDays(10), new BigDecimal("39.00"), 200, 1, Set.of(UNIDADE), null, false)));
        AplicacaoDoCupom aplicacao = new AplicacaoDoCupom(cupons, usos);
        for (String pedido : List.of("enviado", "em-preparo", "concluido")) {
            aplicacao.aplicar("FILA10", new PedidoParaCupom(pedido, "cliente-" + pedido, UNIDADE, new BigDecimal("69.80"),
                    false), HOJE, RELOGIO.instant());
        }
        pedidos.estados.put("enviado", EstadoDoPedido.ENVIADO);
        pedidos.estados.put("em-preparo", EstadoDoPedido.EM_PREPARO);
        pedidos.estados.put("concluido", EstadoDoPedido.CONCLUIDO);
        servico = new PedidosDaUnidadeServicoAplicacao(pedidos, null, preparo, aplicacao, RELOGIO);
    }

    @Test
    void cancelarEnviadoGravaOMotivoNaTransicaoELiberaOUso() {
        servico.cancelar("enviado", "  cliente desistiu por telefone ");

        assertEquals(List.of("enviado: cliente desistiu por telefone"), pedidos.cancelados);
        assertTrue(preparo.devolvidos.isEmpty());
        assertTrue(usos.porPedido("enviado").orElseThrow().liberadoEm().isPresent());
    }

    @Test
    void cancelarEmPreparoDevolveOEstoquePelaF1EMotivaACancelamento() {
        servico.cancelar("em-preparo", "insumo estragado");

        assertEquals(List.of("em-preparo"), preparo.devolvidos);
        assertEquals(List.of("em-preparo: insumo estragado"), pedidos.motivados);
        assertTrue(usos.porPedido("em-preparo").orElseThrow().liberadoEm().isPresent());
    }

    @Test
    void semMotivoOuConcluidoNadaMudaEOUsoContinuaConsumido() {
        RegraDeNegocioException semMotivo = assertThrows(RegraDeNegocioException.class,
                () -> servico.cancelar("enviado", " "));
        assertEquals("informe o motivo do cancelamento", semMotivo.getMessage());
        RegraDeNegocioException concluido = assertThrows(RegraDeNegocioException.class,
                () -> servico.cancelar("concluido", "pedido frio"));
        assertEquals("pedido concluído só é cancelado pelo desfecho da entrega", concluido.getMessage());

        assertTrue(pedidos.cancelados.isEmpty());
        assertTrue(usos.porPedido("enviado").orElseThrow().isAtivo());
        assertTrue(usos.porPedido("concluido").orElseThrow().isAtivo());
    }

    /** A devolução da F1 vista pela F10, sem estoque nem banco. */
    private static class Devolucao extends PreparoServicoAplicacao {

        private final List<String> devolvidos = new ArrayList<>();

        Devolucao() {
            super(null, null, null, null, null);
        }

        @Override
        public void cancelar(String pedidoId) {
            devolvidos.add(pedidoId);
        }
    }

    private static class Pedidos implements PedidoComCupomRepositorio {

        private final Map<String, EstadoDoPedido> estados = new LinkedHashMap<>();
        private final List<String> cancelados = new ArrayList<>();
        private final List<String> motivados = new ArrayList<>();

        @Override
        public void registrarEnvio(String pedidoId, Modalidade modalidade, TotalDoPedido total, Optional<String> cupom,
                Map<String, BigDecimal> precoPorProduto, Optional<Coordenada> coordenada) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean clienteTemPedidoAnterior(String clienteId, String exceto) {
            return false;
        }

        @Override
        public Optional<EstadoDoPedido> estadoParaAlterar(String pedidoId) {
            return Optional.ofNullable(estados.get(pedidoId));
        }

        @Override
        public void marcarCancelado(String pedidoId, String motivo) {
            cancelados.add(pedidoId + ": " + motivo);
        }

        @Override
        public void motivarCancelamento(String pedidoId, String motivo) {
            motivados.add(pedidoId + ": " + motivo);
        }

        @Override
        public List<PedidoDaUnidade> daUnidade(String unidadeId) {
            return List.of();
        }

        @Override
        public Optional<DetalheDoPedido> detalhe(String pedidoId) {
            return Optional.empty();
        }
    }

    private static class Cupons implements CupomRepositorio {

        private final Map<CupomId, Cupom> cupons = new LinkedHashMap<>();

        @Override
        public void salvar(Cupom cupom) {
            cupons.put(cupom.id(), cupom);
        }

        @Override
        public Optional<Cupom> porId(CupomId id) {
            return Optional.ofNullable(cupons.get(id));
        }

        @Override
        public Optional<Cupom> porCodigo(String codigo) {
            return cupons.values().stream().filter(cupom -> cupom.codigo().equals(codigo)).findFirst();
        }

        @Override
        public Optional<Cupom> porCodigoParaAplicar(String codigo) {
            return porCodigo(codigo);
        }

        @Override
        public List<Cupom> todos() {
            return List.copyOf(cupons.values());
        }
    }

    private static class Usos implements UsoDoCupomRepositorio {

        private final Map<UUID, UsoDoCupom> usos = new LinkedHashMap<>();

        @Override
        public void salvar(UsoDoCupom uso) {
            usos.put(uso.id(), uso);
        }

        @Override
        public Optional<UsoDoCupom> porPedido(String pedidoId) {
            return usos.values().stream().filter(uso -> uso.pedidoId().equals(pedidoId)).findFirst();
        }

        @Override
        public long ativosDoCupom(CupomId cupomId) {
            return usos.values().stream().filter(uso -> uso.cupomId().equals(cupomId)).filter(UsoDoCupom::isAtivo).count();
        }

        @Override
        public long ativosDoCliente(CupomId cupomId, String clienteId) {
            return usos.values().stream().filter(uso -> uso.cupomId().equals(cupomId))
                    .filter(uso -> uso.clienteId().equals(clienteId)).filter(UsoDoCupom::isAtivo).count();
        }
    }
}
