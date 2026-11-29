package br.edu.cesar.filafood.aplicacao.recorrencia;

import static org.junit.jupiter.api.Assertions.*;
import br.edu.cesar.filafood.dominio.recorrencia.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class RecorrenciaServicoAplicacaoTest {
    static final Instant CONFIRMACAO = Instant.parse("2026-10-20T12:00:00Z");
    static final Instant GERACAO = Instant.parse("2026-10-21T13:00:00Z");
    static final LocalDate DATA = LocalDate.of(2026, 10, 21);
    final RepositorioEmMemoria repositorio = new RepositorioEmMemoria();
    RecorrenciaServicoAplicacao servico(Instant momento) {
        return new RecorrenciaServicoAplicacao(repositorio, Clock.fixed(momento, ZoneOffset.UTC));
    }
    String cadastrar(String cliente) {
        var agenda = new AgendaSemanal(Set.of(DayOfWeek.WEDNESDAY), DATA, LocalTime.of(10, 0),
                LocalTime.NOON, LocalTime.of(13, 0), ZoneId.of("America/Sao_Paulo"));
        return servico(CONFIRMACAO).cadastrar(cliente, new RecorrenciaServicoAplicacao.NovoPlano("Almoço", "e1",
                List.of(new ItemDoPlano("produto", 2)), agenda, new BigDecimal("45")));
    }
    @Test void cadastraEListaSomenteClienteInformado() {
        String id = cadastrar("c1"); cadastrar("c2");
        assertEquals(List.of(id), servico(CONFIRMACAO).listar("c1").stream().map(EstadoPersistidoDoPlano::id).toList());
        assertTrue(servico(CONFIRMACAO).listar("c3").isEmpty());
    }
    @Test void outroClienteNaoConsultaNemAlteraPlano() {
        String id = cadastrar("c1");
        assertThrows(RegraDeRecorrenciaException.class, () -> servico(GERACAO).consultar("c2", id));
        assertThrows(RegraDeRecorrenciaException.class, () -> servico(GERACAO).cancelar("c2", id));
        assertEquals(PlanoRecorrente.Estado.ATIVO, servico(GERACAO).consultar("c1", id).estado());
    }
    @Test void novaInstanciaRecuperaAutorizacaoERegistraPedido() {
        String id = cadastrar("c1");
        var primeira = servico(GERACAO).avaliar("c1", id, DATA, Map.of("produto", new BigDecimal("19.50")));
        assertEquals(primeira, servico(GERACAO.plusSeconds(1)).avaliar("c1", id, DATA, Map.of("produto", BigDecimal.TEN)));
        servico(GERACAO).registrarPedido("c1", id, DATA, "pedido-1");
        assertEquals("pedido-1", servico(GERACAO).consultar("c1", id).ocorrencias().get(0).pedidoId());
        assertTrue(repositorio.bloqueios >= 3);
    }
    @Test void regraRecusadaNaoSalvaAlteracao() {
        String id = cadastrar("c1"); int antes = repositorio.gravacoes;
        assertThrows(RegraDeRecorrenciaException.class, () -> servico(GERACAO).avaliar("c1", id, DATA, Map.of()));
        assertEquals(antes, repositorio.gravacoes);
        assertTrue(servico(GERACAO).consultar("c1", id).ocorrencias().isEmpty());
    }
    @Test void pausaEPuloSaoPreservadosEntreChamadas() {
        String id = cadastrar("c1");
        servico(CONFIRMACAO.plusSeconds(1)).pular("c1", id, DATA);
        servico(CONFIRMACAO.plusSeconds(2)).pausar("c1", id);
        var s = servico(GERACAO).consultar("c1", id);
        assertEquals(PlanoRecorrente.Estado.PAUSADO, s.estado());
        assertEquals(Ocorrencia.Estado.PULADA, s.ocorrencias().get(0).estado());
    }
    @Test void clienteVazioNaoConsultaRepositorio() {
        assertThrows(RegraDeRecorrenciaException.class, () -> servico(GERACAO).listar(" "));
        assertThrows(RegraDeRecorrenciaException.class, () -> servico(GERACAO).cancelar(null, "p1"));
        assertEquals(0, repositorio.bloqueios);
    }
    /** Dublê copia estado para evitar que referências mutáveis escondam ausência de salvar. Não simula transações. */
    static class RepositorioEmMemoria implements PlanosRecorrentesRepositorioAplicacao {
        final Map<String, EstadoPersistidoDoPlano> dados = new HashMap<>();
        int gravacoes, bloqueios;
        public void inserir(PlanoRecorrente p) { dados.put(p.id(), p.estadoPersistido()); gravacoes++; }
        public Optional<PlanoRecorrente> buscarDoCliente(String id, String c) {
            return Optional.ofNullable(dados.get(id)).filter(s -> s.clienteId().equals(c)).map(PlanoRecorrente::reconstituir);
        }
        public Optional<PlanoRecorrente> bloquearDoCliente(String id, String c) { bloqueios++; return buscarDoCliente(id, c); }
        public List<PlanoRecorrente> listarDoCliente(String c) {
            return dados.values().stream().filter(s -> s.clienteId().equals(c)).map(PlanoRecorrente::reconstituir).toList();
        }
        public void atualizar(PlanoRecorrente p) { dados.put(p.id(), p.estadoPersistido()); gravacoes++; }
    }
}
