package br.edu.cesar.filafood.dominio.recorrencia;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

class PlanoRecorrenteTest {
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate QUARTA = LocalDate.of(2026, 10, 21);
    private static Instant momento(String dataHora) { return LocalDateTime.parse(dataHora).atZone(FUSO).toInstant(); }
    private static AgendaSemanal agenda() {
        return new AgendaSemanal(Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                QUARTA, LocalTime.of(10, 0), LocalTime.NOON, LocalTime.of(13, 0), FUSO);
    }
    private static PlanoRecorrente plano() {
        return new PlanoRecorrente("RC01", "cliente", "Almoço", "endereco-1",
                List.of(new ItemDoPlano("classico", 2)), agenda(), new BigDecimal("45"), momento("2026-10-20T09:00"));
    }
    private static Ocorrencia avaliar(PlanoRecorrente p, String preco) {
        return p.avaliarOcorrencia(QUARTA, Map.of("classico", new BigDecimal(preco)), momento("2026-10-21T10:00"));
    }
    @Test void consultaAgendaDoPrototipoSemGerarPedidos() {
        var p = plano();
        assertEquals(List.of(momento("2026-10-21T10:00"), momento("2026-10-23T10:00"),
                momento("2026-10-26T10:00")), p.proximasOcorrencias(momento("2026-10-20T09:00"), 3));
        assertTrue(p.historico().isEmpty());
    }
    @Test void rejeitaCamposInvalidos() {
        assertThrows(RegraDeRecorrenciaException.class, () -> new ItemDoPlano("classico", 0));
        assertThrows(RegraDeRecorrenciaException.class, () -> new ItemDoPlano(" ", 1));
        assertThrows(RegraDeRecorrenciaException.class, () -> new AgendaSemanal(Set.of(), QUARTA,
                LocalTime.of(10, 0), LocalTime.NOON, LocalTime.of(13, 0), FUSO));
        assertThrows(RegraDeRecorrenciaException.class, () -> new PlanoRecorrente("p", "c", " ", "e",
                List.of(new ItemDoPlano("a", 1)), agenda(), BigDecimal.TEN, momento("2026-10-20T09:00")));
        assertThrows(RegraDeRecorrenciaException.class, () -> new PlanoRecorrente("p", "c", "n", "e",
                List.of(new ItemDoPlano("a", 1)), agenda(), BigDecimal.ZERO, momento("2026-10-20T09:00")));
    }
    @Test void rejeitaInicioPassadoEProdutoDuplicado() {
        assertThrows(RegraDeRecorrenciaException.class, () -> new PlanoRecorrente("p", "c", "n", "e",
                List.of(new ItemDoPlano("a", 1)), agenda(), BigDecimal.TEN, momento("2026-10-22T09:00")));
        assertThrows(RegraDeRecorrenciaException.class, () -> new PlanoRecorrente("p", "c", "n", "e",
                List.of(new ItemDoPlano("a", 1), new ItemDoPlano("a", 2)), agenda(), BigDecimal.TEN,
                momento("2026-10-20T09:00")));
    }
    @Test void separaHorarioDeGeracaoEJanelaEConsideraFuso() {
        var a = agenda();
        assertEquals(Instant.parse("2026-10-21T13:00:00Z"), a.momentoDaGeracao(QUARTA));
        assertEquals(LocalTime.NOON, a.janelaInicio());
        assertThrows(RegraDeRecorrenciaException.class, () -> new AgendaSemanal(a.dias(), QUARTA,
                LocalTime.of(14, 0), LocalTime.NOON, LocalTime.of(13, 0), FUSO));
    }
    @Test void autorizaCalculandoQuantidadeEPrecoAtual() {
        var p = plano(); var o = avaliar(p, "19.50");
        assertEquals(Ocorrencia.Estado.AUTORIZADA, o.estado());
        assertEquals(new BigDecimal("39.00"), o.totalProdutos());
        assertNull(o.pedidoId());
        assertEquals(List.of(o), p.autorizacoesPendentes());
    }
    @Test void aceitaIgualAoLimite() {
        assertEquals(Ocorrencia.Estado.AUTORIZADA, avaliar(plano(), "22.50").estado());
    }
    @Test void acimaDoLimiteRegistraMotivoSemCancelarPlano() {
        var p = plano(); var o = avaliar(p, "24");
        assertEquals(Ocorrencia.Estado.NAO_GERADA, o.estado());
        assertEquals("o valor dos produtos excede o limite do plano", o.motivo());
        assertNull(o.pedidoId()); assertTrue(p.autorizacoesPendentes().isEmpty());
        assertEquals(PlanoRecorrente.Estado.ATIVO, p.estado());
        assertThrows(RegraDeRecorrenciaException.class, () -> p.registrarPedido(QUARTA, "p1"));
    }
    @Test void replayPreservaPrecoEDecisaoOriginais() {
        var p = plano(); var original = avaliar(p, "19.50");
        assertSame(original, avaliar(p, "24"));
        assertEquals(1, p.historico().size());
        var bloqueado = plano(); var primeira = avaliar(bloqueado, "24");
        assertSame(primeira, avaliar(bloqueado, "19"));
    }
    @Test void precoAusenteNegativoOuFracionarioNaoGravaOcorrencia() {
        var p = plano();
        assertThrows(RegraDeRecorrenciaException.class, () -> p.avaliarOcorrencia(QUARTA,
                Map.of(), momento("2026-10-21T10:00")));
        assertThrows(RegraDeRecorrenciaException.class, () -> avaliar(p, "-1"));
        assertThrows(RegraDeRecorrenciaException.class, () -> avaliar(p, "1.001"));
        assertTrue(p.historico().isEmpty());
        assertEquals(Ocorrencia.Estado.AUTORIZADA, avaliar(p, "19.50").estado());
    }
    @Test void pausaBloqueiaNovasDecisoesEPreservaPedido() {
        var p = plano(); avaliar(p, "19.50"); p.registrarPedido(QUARTA, "2601");
        assertTrue(p.pausar(momento("2026-10-21T11:00")));
        assertFalse(p.pausar(momento("2026-10-21T11:01")));
        assertTrue(p.proximasOcorrencias(momento("2026-10-22T09:00"), 3).isEmpty());
        assertThrows(RegraDeRecorrenciaException.class, () -> p.avaliarOcorrencia(QUARTA.plusDays(2),
                Map.of("classico", BigDecimal.TEN), momento("2026-10-23T10:00")));
        assertEquals("2601", p.historico().get(0).pedidoId());
    }
    @Test void retomadaNaoRecuperaOcorrenciasDaPausa() {
        var p = plano(); p.pausar(momento("2026-10-20T10:00"));
        p.retomar(momento("2026-10-22T15:00"));
        assertEquals(List.of(momento("2026-10-23T10:00")), p.proximasOcorrencias(momento("2026-10-22T15:00"), 1));
        assertThrows(RegraDeRecorrenciaException.class, () -> p.avaliarOcorrencia(QUARTA,
                Map.of("classico", BigDecimal.TEN), momento("2026-10-22T15:01")));
    }
    @Test void retomadaDepoisDoHorarioNaoGeraNoMesmoDia() {
        var p = plano(); p.pausar(momento("2026-10-20T10:00"));
        p.retomar(momento("2026-10-21T11:00"));
        assertThrows(RegraDeRecorrenciaException.class, () -> p.avaliarOcorrencia(QUARTA,
                Map.of("classico", BigDecimal.TEN), momento("2026-10-21T11:01")));
        assertEquals(List.of(momento("2026-10-23T10:00")), p.proximasOcorrencias(momento("2026-10-21T11:00"), 1));
    }
    @Test void retomarAtivoNaoDescartaOcorrenciaPendenteDoDia() {
        var p = plano(); assertFalse(p.retomar(momento("2026-10-21T11:00")));
        assertEquals(Ocorrencia.Estado.AUTORIZADA, p.avaliarOcorrencia(QUARTA,
                Map.of("classico", BigDecimal.TEN), momento("2026-10-21T11:01")).estado());
    }
    @Test void cancelarPreservaHistoricoENaoPermiteRetomar() {
        var p = plano(); avaliar(p, "19.50"); p.registrarPedido(QUARTA, "2601");
        assertTrue(p.cancelar(momento("2026-10-21T11:00")));
        assertFalse(p.cancelar(momento("2026-10-21T11:01")));
        assertThrows(RegraDeRecorrenciaException.class, () -> p.retomar(momento("2026-10-21T12:00")));
        assertEquals("2601", p.historico().get(0).pedidoId());
        assertTrue(p.proximasOcorrencias(momento("2026-10-22T09:00"), 1).isEmpty());
    }
    @Test void pularAfetaSomenteUmaDataEReplayNaoAutoriza() {
        var p = plano();
        assertTrue(p.pular(QUARTA, momento("2026-10-21T09:59")));
        assertFalse(p.pular(QUARTA, momento("2026-10-21T10:01")));
        assertEquals(Ocorrencia.Estado.PULADA, avaliar(p, "19.50").estado());
        assertEquals(List.of(momento("2026-10-23T10:00")), p.proximasOcorrencias(momento("2026-10-21T09:59"), 1));
    }
    @Test void puloRecusadoNoHorarioOuDepoisDeAutorizar() {
        var p = plano();
        assertThrows(RegraDeRecorrenciaException.class, () -> p.pular(QUARTA, momento("2026-10-21T10:00")));
        avaliar(p, "19.50");
        assertThrows(RegraDeRecorrenciaException.class, () -> p.pular(QUARTA, momento("2026-10-21T10:01")));
    }
    @Test void naoGeraAntesDoHorarioNemEmDataForaDaAgenda() {
        var p = plano();
        assertThrows(RegraDeRecorrenciaException.class, () -> p.avaliarOcorrencia(QUARTA,
                Map.of("classico", BigDecimal.TEN), momento("2026-10-21T09:59")));
        assertThrows(RegraDeRecorrenciaException.class, () -> p.avaliarOcorrencia(QUARTA.plusDays(1),
                Map.of("classico", BigDecimal.TEN), momento("2026-10-22T10:00")));
        assertTrue(p.historico().isEmpty());
    }
    @Test void naoRecuperaDiasPassadosMasAceitaAtrasoNoMesmoDia() {
        var p = plano();
        assertThrows(RegraDeRecorrenciaException.class, () -> p.avaliarOcorrencia(QUARTA,
                Map.of("classico", BigDecimal.TEN), momento("2026-10-22T10:00")));
        assertEquals(Ocorrencia.Estado.AUTORIZADA, p.avaliarOcorrencia(QUARTA,
                Map.of("classico", BigDecimal.TEN), momento("2026-10-21T11:00")).estado());
    }
    @Test void retornoDoPedidoEIdempotenteERejeitaOutroId() {
        var p = plano(); avaliar(p, "19.50");
        var o = p.registrarPedido(QUARTA, "2601");
        assertSame(o, p.registrarPedido(QUARTA, "2601"));
        assertSame(o, avaliar(p, "100"));
        assertThrows(RegraDeRecorrenciaException.class, () -> p.registrarPedido(QUARTA, "2602"));
        assertTrue(p.autorizacoesPendentes().isEmpty());
    }
    @Test void autorizacaoPendenteSobreviveAPausaECancelamentoParaConciliacao() {
        var p = plano(); var o = avaliar(p, "19.50");
        p.cancelar(momento("2026-10-21T10:01"));
        assertEquals(List.of(o), p.autorizacoesPendentes());
        assertEquals("2601", p.registrarPedido(QUARTA, "2601").pedidoId());
        assertEquals(PlanoRecorrente.Estado.CANCELADO, p.estado());
    }
    @Test void colecoesSaoImutaveis() {
        var p = plano(); var o = avaliar(p, "19.50");
        assertThrows(UnsupportedOperationException.class, () -> p.itens().clear());
        assertThrows(UnsupportedOperationException.class, () -> p.historico().clear());
        assertThrows(UnsupportedOperationException.class, () -> o.precosUnitarios().clear());
        assertThrows(UnsupportedOperationException.class, () -> p.agenda().dias().clear());
    }
    @Test void rejeitaControlesComRelogioRetrocedendo() {
        var p = plano(); p.pausar(momento("2026-10-21T11:00"));
        assertThrows(RegraDeRecorrenciaException.class, () -> p.retomar(momento("2026-10-21T10:59")));
        assertEquals(PlanoRecorrente.Estado.PAUSADO, p.estado());
    }
    @Test void duasAvaliacoesConcorrentesProduzemUmaIntencao() throws Exception {
        var p = plano(); var inicio = new CountDownLatch(1); var pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Ocorrencia> tarefa = () -> {
                assertTrue(inicio.await(5, TimeUnit.SECONDS)); return avaliar(p, "19.50"); };
            var a = pool.submit(tarefa); var b = pool.submit(tarefa); inicio.countDown();
            assertSame(a.get(5, TimeUnit.SECONDS), b.get(5, TimeUnit.SECONDS));
            assertEquals(1, p.historico().size());
            assertEquals(1, p.autorizacoesPendentes().size());
        } finally { pool.shutdownNow(); }
    }
}
