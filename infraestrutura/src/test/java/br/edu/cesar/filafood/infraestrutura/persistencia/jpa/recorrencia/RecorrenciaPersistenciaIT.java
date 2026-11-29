package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.recorrencia;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import br.edu.cesar.filafood.aplicacao.recorrencia.*;
import br.edu.cesar.filafood.dominio.recorrencia.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;
import org.junit.jupiter.api.*;

/** Cria/remove apenas um schema aleatório próprio; requer usuário com CREATE no banco de teste. */
class RecorrenciaPersistenciaIT {
    static EntityManagerFactory factory;
    static String url, usuario, senha, schema;
    static final LocalDate DATA = LocalDate.of(2026, 10, 21);
    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    static final Instant GERACAO = Instant.parse("2026-10-21T13:00:00Z");

    @BeforeAll static void prepararBanco() throws Exception {
        url = System.getenv("F9_TEST_JDBC_URL");
        assumeTrue(url != null && !url.isBlank(), "defina F9_TEST_JDBC_URL para executar o teste PostgreSQL");
        usuario = System.getenv().getOrDefault("F9_TEST_DB_USER", "postgres");
        senha = System.getenv().getOrDefault("F9_TEST_DB_PASSWORD", "");
        schema = "teste_f9_" + UUID.randomUUID().toString().replace("-", "");
        try (var c = DriverManager.getConnection(url, usuario, senha); var stmt = c.createStatement()) {
            stmt.execute("CREATE SCHEMA " + schema);
            stmt.execute("SET search_path TO " + schema);
            try (var input = RecorrenciaPersistenciaIT.class.getResourceAsStream("/db/migration/V007__recorrencia.sql")) {
                assertNotNull(input);
                String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                for (String comando : sql.split(";")) if (!comando.isBlank()) stmt.execute(comando);
            }
        }
        Map<String, Object> props = new HashMap<>();
        props.put("jakarta.persistence.jdbc.url", url);
        props.put("jakarta.persistence.jdbc.user", usuario);
        props.put("jakarta.persistence.jdbc.password", senha);
        props.put("hibernate.default_schema", schema);
        props.put("hibernate.hbm2ddl.auto", "validate");
        factory = Persistence.createEntityManagerFactory("recorrencia-teste", props);
    }
    @AfterAll static void limpar() throws Exception {
        if (factory != null) factory.close();
        if (schema != null && schema.matches("teste_f9_[a-f0-9]{32}")) {
            try (var c = DriverManager.getConnection(url, usuario, senha); var s = c.createStatement()) {
                s.execute("DROP SCHEMA " + schema + " CASCADE");
            }
        }
    }
    static <T> T transacao(Function<PlanosRecorrentesJpaAdapter, T> acao) {
        var em = factory.createEntityManager();
        try {
            em.getTransaction().begin();
            em.createNativeQuery("SET LOCAL lock_timeout = '5s'").executeUpdate();
            T resultado = acao.apply(new PlanosRecorrentesJpaAdapter(em));
            em.getTransaction().commit(); return resultado;
        } catch (RuntimeException | Error erro) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw erro;
        } finally { em.close(); }
    }
    static RecorrenciaServicoAplicacao servico(PlanosRecorrentesJpaAdapter r, Instant agora) {
        return new RecorrenciaServicoAplicacao(r, Clock.fixed(agora, ZoneOffset.UTC));
    }
    static String novo(String cliente) {
        var agenda = new AgendaSemanal(Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                DATA, LocalTime.of(10, 0), LocalTime.NOON, LocalTime.of(13, 0), FUSO);
        var comando = new RecorrenciaServicoAplicacao.NovoPlano("Almoço", "e1",
                List.of(new ItemDoPlano("classico", 2)), agenda, new BigDecimal("45"));
        return transacao(r -> servico(r, GERACAO.minusSeconds(86400)).cadastrar(cliente, comando));
    }
    static Ocorrencia avaliar(String id) {
        return transacao(r -> servico(r, GERACAO).avaliar("cliente", id, DATA, Map.of("classico", new BigDecimal("19.50"))));
    }
    @Test void recuperaAutorizacaoEmOutraSessaoSemRecalcularOuDuplicar() {
        String id = novo("cliente"); var primeira = avaliar(id);
        var recuperada = transacao(r -> r.buscarDoCliente(id, "cliente").orElseThrow());
        assertEquals(List.of(primeira), recuperada.autorizacoesPendentes());
        var replay = transacao(r -> servico(r, GERACAO.plusSeconds(1)).avaliar("cliente", id, DATA,
                Map.of("classico", new BigDecimal("24"))));
        assertEquals(primeira, replay);
        String pedido = UUID.randomUUID().toString();
        transacao(r -> servico(r, GERACAO).registrarPedido("cliente", id, DATA, pedido));
        var finalizado = transacao(r -> servico(r, GERACAO).consultar("cliente", id));
        assertEquals(1, finalizado.ocorrencias().size());
        assertEquals(pedido, finalizado.ocorrencias().get(0).pedidoId());
    }
    @Test void consultaEAlteracaoDeOutroClienteSaoRecusadas() {
        String id = novo("cliente");
        assertTrue(transacao(r -> servico(r, GERACAO).listar("intruso")).isEmpty());
        var erro = assertThrows(RegraDeRecorrenciaException.class,
                () -> transacao(r -> servico(r, GERACAO).consultar("intruso", id)));
        assertEquals("plano não encontrado para o cliente", erro.getMessage());
        assertThrows(RegraDeRecorrenciaException.class, () -> transacao(r -> {
            servico(r, GERACAO).cancelar("intruso", id); return null; }));
        assertEquals(PlanoRecorrente.Estado.ATIVO, transacao(r -> servico(r, GERACAO).consultar("cliente", id)).estado());
    }
    @Test void rollbackNaoDeixaAutorizacaoParcial() {
        String id = novo("cliente");
        assertThrows(IllegalStateException.class, () -> transacao(r -> {
            servico(r, GERACAO).avaliar("cliente", id, DATA, Map.of("classico", BigDecimal.TEN));
            throw new IllegalStateException("falha simulada antes do commit"); }));
        assertTrue(transacao(r -> servico(r, GERACAO).consultar("cliente", id)).ocorrencias().isEmpty());
        assertEquals(Ocorrencia.Estado.AUTORIZADA, avaliar(id).estado());
    }
    @Test void duasTransacoesGeramUmaOcorrencia() throws Exception {
        String id = novo("cliente");
        var inicio = new CountDownLatch(1); var pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Ocorrencia> tarefa = () -> { assertTrue(inicio.await(5, TimeUnit.SECONDS)); return avaliar(id); };
            var a = pool.submit(tarefa); var b = pool.submit(tarefa); inicio.countDown();
            assertEquals(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
            assertEquals(1, transacao(r -> servico(r, GERACAO).consultar("cliente", id)).ocorrencias().size());
        } finally { pool.shutdownNow(); }
    }
    @Test void cancelamentoConcorrenteComAvaliacaoPreservaDecisaoCoerente() throws Exception {
        String id = novo("cliente");
        var inicio = new CountDownLatch(1); var pool = Executors.newFixedThreadPool(2);
        try {
            var a = pool.submit(() -> {
                assertTrue(inicio.await(5, TimeUnit.SECONDS));
                try { avaliar(id); return true; } catch (RegraDeRecorrenciaException e) {
                    assertEquals("o plano não está ativo", e.getMessage()); return false;
                }
            });
            var b = pool.submit(() -> {
                assertTrue(inicio.await(5, TimeUnit.SECONDS));
                transacao(r -> { servico(r, GERACAO).cancelar("cliente", id); return null; }); return true;
            });
            inicio.countDown(); boolean autorizou = a.get(10, TimeUnit.SECONDS); assertTrue(b.get(10, TimeUnit.SECONDS));
            var s = transacao(r -> servico(r, GERACAO).consultar("cliente", id));
            assertEquals(PlanoRecorrente.Estado.CANCELADO, s.estado());
            assertEquals(autorizou ? 1 : 0, s.ocorrencias().size());
        } finally { pool.shutdownNow(); }
    }
    @Test void bancoRecusaChaveDeOcorrenciaDuplicada() throws Exception {
        String id = novo("cliente"); avaliar(id);
        try (var c = DriverManager.getConnection(url, usuario, senha);
                var ps = c.prepareStatement("INSERT INTO " + schema + ".recorrencia_ocorrencia SELECT * FROM "
                        + schema + ".recorrencia_ocorrencia WHERE plano_id = ?")) {
            ps.setString(1, id);
            assertEquals("23505", assertThrows(SQLException.class, ps::executeUpdate).getSQLState());
        }
    }
}
