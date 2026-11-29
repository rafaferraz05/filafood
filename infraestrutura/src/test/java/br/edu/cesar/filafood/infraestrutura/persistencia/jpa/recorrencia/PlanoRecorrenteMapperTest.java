package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.recorrencia;

import static org.junit.jupiter.api.Assertions.*;
import br.edu.cesar.filafood.dominio.recorrencia.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class PlanoRecorrenteMapperTest {
    static final Instant AGORA = Instant.parse("2026-10-20T12:00:00Z");
    static final Instant GERACAO = AGORA.plusSeconds(90000);
    static final LocalDate DATA = LocalDate.of(2026, 10, 21);
    static PlanoRecorrente plano() {
        var a = new AgendaSemanal(Set.of(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), DATA,
                LocalTime.of(10, 0), LocalTime.NOON, LocalTime.of(13, 0), ZoneId.of("America/Sao_Paulo"));
        return new PlanoRecorrente("p1", "c1", "Almoço", "e1", List.of(new ItemDoPlano("produto", 2)), a,
                new BigDecimal("45"), AGORA);
    }
    @Test void restauraIntencaoSemExecutarGeracaoNovamente() {
        var p = plano();
        var primeira = p.avaliarOcorrencia(DATA, Map.of("produto", new BigDecimal("19.50")), GERACAO);
        var outraInstancia = PlanoRecorrenteMapper.paraDominio(PlanoRecorrenteMapper.paraJpa(p));
        assertEquals(p.estadoPersistido(), outraInstancia.estadoPersistido());
        assertEquals(primeira, outraInstancia.avaliarOcorrencia(DATA, Map.of("produto", new BigDecimal("24")), GERACAO));
        assertEquals(1, outraInstancia.autorizacoesPendentes().size());
    }
    @Test void restauraCanceladoPreservandoIntencaoParaConciliacao() {
        var p = plano(); p.avaliarOcorrencia(DATA, Map.of("produto", BigDecimal.TEN), GERACAO);
        p.cancelar(GERACAO.plusSeconds(1));
        var restaurado = PlanoRecorrenteMapper.paraDominio(PlanoRecorrenteMapper.paraJpa(p));
        assertEquals(PlanoRecorrente.Estado.CANCELADO, restaurado.estado());
        assertEquals(1, restaurado.autorizacoesPendentes().size());
        assertEquals("pedido", restaurado.registrarPedido(DATA, "pedido").pedidoId());
    }
    @Test void atualizaOcorrenciaSemSubstituirEntidadeExistente() {
        var p = plano(); p.avaliarOcorrencia(DATA, Map.of("produto", BigDecimal.TEN), GERACAO);
        var j = PlanoRecorrenteMapper.paraJpa(p); var ocorrenciaOriginal = j.ocorrencias.get(0);
        p.registrarPedido(DATA, "pedido"); PlanoRecorrenteMapper.atualizar(j, p);
        assertSame(ocorrenciaOriginal, j.ocorrencias.get(0));
        assertEquals(1, j.ocorrencias.size());
        assertEquals("pedido", PlanoRecorrenteMapper.paraDominio(j).historico().get(0).pedidoId());
    }
    @Test void preservaPuloEPausaAposReconstituicao() {
        var p = plano(); p.pular(DATA, AGORA.plusSeconds(1)); p.pausar(AGORA.plusSeconds(2));
        var restaurado = PlanoRecorrenteMapper.paraDominio(PlanoRecorrenteMapper.paraJpa(p));
        assertEquals(p.estadoPersistido(), restaurado.estadoPersistido());
        assertEquals(Ocorrencia.Estado.PULADA, restaurado.historico().get(0).estado());
    }
    @Test void rejeitaFotografiaComTotalCorrompido() {
        var p = plano(); p.avaliarOcorrencia(DATA, Map.of("produto", BigDecimal.TEN), GERACAO);
        var j = PlanoRecorrenteMapper.paraJpa(p); j.ocorrencias.get(0).totalProdutos = BigDecimal.ONE;
        assertThrows(RegraDeRecorrenciaException.class, () -> PlanoRecorrenteMapper.paraDominio(j));
    }
}
