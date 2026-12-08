package br.edu.cesar.filafood.aplicacao.preparo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.edu.cesar.filafood.aplicacao.estoque.preparo.PreparoServicoAplicacao;
import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaRepositorio;
import br.edu.cesar.filafood.dominio.preparo.atraso.VigilanciaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoRepositorio;
import br.edu.cesar.filafood.dominio.preparo.fila.Destino;
import br.edu.cesar.filafood.dominio.preparo.fila.EstadoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.ItemDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;

/**
 * Fluxo de aplicação da F11 com a F1 trocada por um dublê: o início do preparo passa pela baixa, o
 * último item pronto conclui pela F1, a fila da estação filtra os pedidos e o alerta sai uma vez.
 */
class FilaDePreparoServicoAplicacaoTest {

    private static final String UNIDADE = "unidade-1";
    private static final Instant AGORA = Instant.parse("2026-10-20T22:30:00Z");

    private final EstacaoDePreparo chapa = new EstacaoDePreparo(EstacaoId.novo(), UNIDADE, "Chapa", 4);
    private final EstacaoDePreparo fritadeira = new EstacaoDePreparo(EstacaoId.novo(), UNIDADE, "Fritadeira", 2);
    private final UUID classico = UUID.randomUUID();
    private final UUID batata = UUID.randomUUID();

    private PedidosNaCozinha pedidos;
    private Alertas alertas;
    private PreparoDaF1 preparo;
    private FilaDePreparoServicoAplicacao fila;
    private PainelDoGestorServicoAplicacao painel;

    @BeforeEach
    void montar() {
        pedidos = new PedidosNaCozinha();
        alertas = new Alertas();
        preparo = new PreparoDaF1();
        Estacoes estacoes = new Estacoes(List.of(chapa, fritadeira));
        Clock relogio = Clock.fixed(AGORA, ZoneId.of("America/Recife"));
        painel = new PainelDoGestorServicoAplicacao(pedidos, estacoes, alertas, new VigilanciaDeAtraso(alertas), relogio);
        fila = new FilaDePreparoServicoAplicacao(pedidos, preparo, painel, relogio);
    }

    @Test
    void inicioDaBaixaPoeEmPreparoEOUltimoItemProntoConcluiPelaF1() {
        pedidos.salvar(pedido("p1", 10, item(classico, chapa, "Clássico", 8), item(batata, fritadeira, "Batata Frita", 6)));

        assertEquals(Optional.empty(), fila.iniciar("p1"));
        assertEquals(List.of("p1"), preparo.iniciados);
        FilaDaCozinha atual = fila.consultar(UNIDADE, Optional.empty());
        assertTrue(atual.fila().isEmpty());
        assertEquals(List.of("1 Clássico", "1 Batata Frita"),
                atual.emPreparo().stream().map(FilaDaCozinha.ItemEmPreparo::item).toList());

        assertFalse(fila.marcarPronto("p1", batata.toString(), fritadeira.id().toString()));
        assertTrue(preparo.concluidos.isEmpty());
        assertTrue(fila.marcarPronto("p1", classico.toString(), chapa.id().toString()));
        assertEquals(List.of("p1"), preparo.concluidos);
    }

    @Test
    void baixaRecusadaDevolveOMotivoERecusaOPedidoSemIniciarOPreparo() {
        pedidos.salvar(pedido("p1", 10, item(classico, chapa, "Clássico", 8)));
        preparo.recusa = Optional.of("falta de saldo do insumo Pão");

        assertEquals(Optional.of("falta de saldo do insumo Pão"), fila.iniciar("p1"));
        assertEquals(EstadoNaCozinha.RECUSADO, pedidos.porId("p1").orElseThrow().estado());
        assertTrue(preparo.concluidos.isEmpty());
    }

    @Test
    void filaDaEstacaoTemSoOsPedidosComItemNelaNaOrdemDaFilaGeral() {
        pedidos.salvar(pedido("so-chapa", 5, item(UUID.randomUUID(), chapa, "Duplo", 10)));
        pedidos.salvar(pedido("com-batata", 20, item(UUID.randomUUID(), chapa, "Clássico", 8),
                item(UUID.randomUUID(), fritadeira, "Batata Frita", 6)));
        pedidos.salvar(pedido("atrasado", -3, item(UUID.randomUUID(), fritadeira, "Batata Frita", 6)));

        assertEquals(List.of("atrasado", "so-chapa", "com-batata"), fila.consultar(UNIDADE, Optional.empty()).fila()
                .stream().map(FilaDaCozinha.PedidoNaFila::pedidoId).toList());
        assertEquals(List.of("atrasado", "com-batata"), fila.consultar(UNIDADE, Optional.of(fritadeira.id().toString()))
                .fila().stream().map(FilaDaCozinha.PedidoNaFila::pedidoId).toList());
    }

    @Test
    void atrasoAcimaDeQuinzeMinutosGravaUmAlertaPorPedidoComAEstacaoDeMaiorCarga() {
        pedidos.salvar(pedido("p1", -16, item(classico, chapa, "Clássico", 8)));
        pedidos.salvar(pedido("p2", -15, item(batata, fritadeira, "Batata Frita", 6)));

        PainelDaCozinha primeiro = painel.consultar(UNIDADE);
        PainelDaCozinha segundo = painel.consultar(UNIDADE);

        assertEquals(1, alertas.gravados.size());
        assertEquals("p1", alertas.gravados.getFirst().pedidoId());
        assertEquals("Chapa", alertas.gravados.getFirst().nomeDaEstacao());
        assertEquals(List.of("p1", "p2"), segundo.atrasados().stream().map(PainelDaCozinha.PedidoAtrasado::pedidoId).toList());
        assertEquals(List.of(true, false), segundo.atrasados().stream().map(PainelDaCozinha.PedidoAtrasado::comAlerta).toList());
        assertEquals(primeiro.alertas(), segundo.alertas());
    }

    private PedidoNaCozinha pedido(String id, long folgaMinutos, ItemDePreparo... itens) {
        return new PedidoNaCozinha(id, UNIDADE, Destino.ENTREGA, AGORA.minus(30, ChronoUnit.MINUTES),
                AGORA.plus(folgaMinutos, ChronoUnit.MINUTES), List.of(itens));
    }

    private static ItemDePreparo item(UUID id, EstacaoDePreparo estacao, String nome, int tempo) {
        return new ItemDePreparo(id, "produto-" + nome, nome, 1, estacao.id(), estacao.nome(), tempo);
    }

    /** A F1 vista pela F11: a baixa e a conclusão, sem estoque nem banco. */
    private static class PreparoDaF1 extends PreparoServicoAplicacao {

        private final List<String> iniciados = new ArrayList<>();
        private final List<String> concluidos = new ArrayList<>();
        private Optional<String> recusa = Optional.empty();

        PreparoDaF1() {
            super(null, null, null, null, null);
        }

        @Override
        public Optional<String> iniciar(String pedidoId) {
            iniciados.add(pedidoId);
            return recusa;
        }

        @Override
        public void concluir(String pedidoId) {
            concluidos.add(pedidoId);
        }
    }

    private static class PedidosNaCozinha implements PedidoNaCozinhaRepositorio {

        private final Map<String, PedidoNaCozinha> pedidos = new LinkedHashMap<>();

        @Override
        public void salvar(PedidoNaCozinha pedido) {
            pedidos.put(pedido.pedidoId(), pedido);
        }

        @Override
        public Optional<PedidoNaCozinha> porId(String pedidoId) {
            return Optional.ofNullable(pedidos.get(pedidoId));
        }

        @Override
        public List<PedidoNaCozinha> abertosDaUnidade(String unidadeId) {
            return pedidos.values().stream().filter(pedido -> pedido.unidadeId().equals(unidadeId))
                    .filter(pedido -> pedido.estado().isAberto()).toList();
        }

        @Override
        public List<PedidoNaCozinha> concluidosDaUnidadeDesde(String unidadeId, Instant desde) {
            return pedidos.values().stream().filter(pedido -> pedido.unidadeId().equals(unidadeId))
                    .filter(pedido -> pedido.concluidoEm().filter(em -> !em.isBefore(desde)).isPresent()).toList();
        }
    }

    private record Estacoes(List<EstacaoDePreparo> estacoes) implements EstacaoRepositorio {

        @Override
        public void salvar(EstacaoDePreparo estacao) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<EstacaoDePreparo> porId(EstacaoId id) {
            return estacoes.stream().filter(estacao -> estacao.id().equals(id)).findFirst();
        }

        @Override
        public Optional<EstacaoDePreparo> porNome(String unidadeId, String nome) {
            return estacoes.stream().filter(estacao -> estacao.nome().equalsIgnoreCase(nome)).findFirst();
        }

        @Override
        public List<EstacaoDePreparo> daUnidade(String unidadeId) {
            return estacoes;
        }
    }

    private static class Alertas implements AlertaRepositorio {

        private final List<AlertaDeAtraso> gravados = new ArrayList<>();

        @Override
        public void salvar(AlertaDeAtraso alerta) {
            gravados.add(alerta);
        }

        @Override
        public boolean existeParaPedido(String pedidoId) {
            return gravados.stream().anyMatch(alerta -> alerta.pedidoId().equals(pedidoId));
        }

        @Override
        public List<AlertaDeAtraso> daUnidade(String unidadeId) {
            return List.copyOf(gravados);
        }
    }
}
