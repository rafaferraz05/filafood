package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.fidelidade;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import br.edu.cesar.filafood.aplicacao.fidelidade.*;
import br.edu.cesar.filafood.dominio.fidelidade.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;
import org.junit.jupiter.api.*;

/** Usa schema exclusivo no banco informado; não requer Docker nem modifica tabelas do projeto. */
class FidelidadePersistenciaIT {
    static EntityManagerFactory factory;
    static String url, usuario, senha, schema;
    static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-11-29T18:00:00Z"), ZoneOffset.UTC);
    @BeforeAll static void preparar() throws Exception {
        url = System.getenv("F8_TEST_JDBC_URL");
        assumeTrue(url != null && !url.isBlank(), "defina F8_TEST_JDBC_URL para executar o teste PostgreSQL");
        usuario = System.getenv().getOrDefault("F8_TEST_DB_USER", "postgres");
        senha = System.getenv().getOrDefault("F8_TEST_DB_PASSWORD", "");
        schema = "teste_f8_" + UUID.randomUUID().toString().replace("-", "");
        try (var c = DriverManager.getConnection(url, usuario, senha); var stmt = c.createStatement()) {
            stmt.execute("CREATE SCHEMA " + schema); stmt.execute("SET search_path TO " + schema);
            try (var input = FidelidadePersistenciaIT.class.getResourceAsStream("/db/migration/V008__fidelidade.sql")) {
                assertNotNull(input);
                for (String sql : new String(input.readAllBytes(), StandardCharsets.UTF_8).split(";"))
                    if (!sql.isBlank()) stmt.execute(sql);
            }
        }
        Map<String, Object> props = new HashMap<>();
        props.put("jakarta.persistence.jdbc.url", url); props.put("jakarta.persistence.jdbc.user", usuario);
        props.put("jakarta.persistence.jdbc.password", senha); props.put("hibernate.default_schema", schema);
        props.put("hibernate.hbm2ddl.auto", "validate");
        factory = Persistence.createEntityManagerFactory("fidelidade-teste", props);
    }
    @AfterAll static void limpar() throws Exception {
        if (factory != null) factory.close();
        if (schema != null && schema.matches("teste_f8_[a-f0-9]{32}")) {
            try (var c = DriverManager.getConnection(url, usuario, senha); var stmt = c.createStatement()) {
                stmt.execute("DROP SCHEMA " + schema + " CASCADE");
            }
        }
    }
    static <T> T tx(Function<FidelidadeJpaAdapter, T> acao) {
        var em = factory.createEntityManager();
        try {
            em.getTransaction().begin(); em.createNativeQuery("SET LOCAL lock_timeout = '5s'").executeUpdate();
            T retorno = acao.apply(new FidelidadeJpaAdapter(em)); em.getTransaction().commit(); return retorno;
        } catch (RuntimeException | Error erro) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback(); throw erro;
        } finally { em.close(); }
    }
    static FidelidadeServicoAplicacao servico(FidelidadeJpaAdapter r) { return new FidelidadeServicoAplicacao(r, RELOGIO); }
    record Dados(String cliente, String recompensa) {}
    static Dados preparar(long pontos) {
        String cliente = UUID.randomUUID().toString();
        String oferta = tx(r -> servico(r).cadastrarRecompensa("Lanche", "produto", 1, 40, true));
        if (pontos > 0) credito(cliente, cliente + "-inicial", BigDecimal.valueOf(pontos), null);
        return new Dados(cliente, oferta);
    }
    static void credito(String cliente, String pedido, BigDecimal valor, String resgate) {
        tx(r -> { servico(r).confirmarEntrega(cliente, pedido, valor, resgate); return null; });
    }
    static EstadoPersistidoDaConta consultar(Dados d) { return tx(r -> servico(r).consultarConta(d.cliente())); }
    static Resgate resgatar(Dados d, String id) { return tx(r -> servico(r).resgatar(d.cliente(), id, d.recompensa())); }
    static <T> List<T> paralelos(Callable<T> a, Callable<T> b) throws Exception {
        var inicio = new CountDownLatch(1); var pool = Executors.newFixedThreadPool(2);
        try {
            var fa = pool.submit(() -> { assertTrue(inicio.await(5, TimeUnit.SECONDS)); return a.call(); });
            var fb = pool.submit(() -> { assertTrue(inicio.await(5, TimeUnit.SECONDS)); return b.call(); });
            inicio.countDown(); return Arrays.asList(fa.get(15, TimeUnit.SECONDS), fb.get(15, TimeUnit.SECONDS));
        } finally { pool.shutdownNow(); }
    }
    @Test void recuperaCreditoSemRepetirEmOutraSessao() {
        var d = preparar(0); String pedido = d.cliente() + "-p1";
        credito(d.cliente(), pedido, new BigDecimal("39.90"), null);
        credito(d.cliente(), pedido, new BigDecimal("39.900"), null);
        assertEquals(39, consultar(d).saldo()); assertEquals(1, consultar(d).extrato().size());
    }
    @Test void consultaAnteriorAoLockNaoSobrescreveCreditoDeOutraTransacao() {
        var d = preparar(10);
        tx(r -> {
            assertEquals(10, servico(r).consultarConta(d.cliente()).saldo());
            credito(d.cliente(), d.cliente() + "-outra", BigDecimal.TEN, null);
            servico(r).confirmarEntrega(d.cliente(), d.cliente() + "-atual", new BigDecimal("20"), null);
            return null;
        });
        assertEquals(40, consultar(d).saldo());
        assertEquals(3, consultar(d).extrato().size());
    }
    @Test void primeiroCreditoConcorrenteCriaUmaContaEUmMovimento() throws Exception {
        var d = preparar(0); String pedido = d.cliente() + "-p1";
        Callable<Boolean> tarefa = () -> { credito(d.cliente(), pedido, BigDecimal.TEN, null); return true; };
        assertEquals(List.of(true, true), paralelos(tarefa, tarefa));
        var s = consultar(d); assertEquals(10, s.saldo()); assertEquals(1, s.extrato().size());
    }
    @Test void doisResgatesNaoGastamOMesmoSaldo() throws Exception {
        var d = preparar(60);
        var resultados = paralelos(() -> tentarResgate(d, "r1"), () -> tentarResgate(d, "r2"));
        assertEquals(1, resultados.stream().filter(Boolean::booleanValue).count());
        assertEquals(20, consultar(d).saldo()); assertEquals(1, consultar(d).resgates().size());
    }
    static boolean tentarResgate(Dados d, String id) {
        try { resgatar(d, id); return true; }
        catch (RegraDeNegocioException e) { assertEquals("saldo de pontos insuficiente", e.getMessage()); return false; }
    }
    @Test void cancelamentosConcorrentesDevolvemUmaVez() throws Exception {
        var d = preparar(60); resgatar(d, "r1");
        Callable<Boolean> cancelar = () -> tx(r -> servico(r).cancelarResgate(d.cliente(), "r1"));
        assertEquals(1, paralelos(cancelar, cancelar).stream().filter(Boolean::booleanValue).count());
        assertEquals(60, consultar(d).saldo()); assertEquals(3, consultar(d).extrato().size());
    }
    @Test void historicoRecuperadoProtegeVinculoNovoDeEventoAntigo() {
        var d = preparar(60); resgatar(d, "r1"); String p1 = d.cliente()+"-1", p2 = d.cliente()+"-2";
        tx(r -> servico(r).vincularResgate(d.cliente(), "r1", p1, d.cliente(), true, true));
        tx(r -> servico(r).liberarResgate(d.cliente(), "r1", p1, ContaDeFidelidade.MotivoDaLiberacao.PEDIDO_CANCELADO));
        tx(r -> servico(r).vincularResgate(d.cliente(), "r1", p2, d.cliente(), true, true));
        boolean liberou = tx(r -> servico(r).liberarResgate(d.cliente(), "r1", p1, ContaDeFidelidade.MotivoDaLiberacao.FALHA_DEFINITIVA));
        assertFalse(liberou);
        assertEquals(p2, consultar(d).resgates().get("r1").pedidoId());
        assertEquals(2, consultar(d).historicoDeVinculos().size());
    }
    @Test void conclusaoInvalidaFazRollbackDoCredito() {
        var d = preparar(60); var antes = consultar(d);
        assertThrows(RegraDeNegocioException.class, () -> credito(d.cliente(), d.cliente()+"-p2", BigDecimal.TEN, "inexistente"));
        assertEquals(antes, consultar(d));
    }
    @Test void alteracaoEExclusaoDoCatalogoPreservamOfertaResgatada() {
        var d = preparar(100); var original = resgatar(d, "r1");
        tx(r -> { servico(r).editarRecompensa(d.recompensa(), "Novo", "outro", 2, 80, true); return null; });
        tx(r -> { servico(r).alterarEstadoDaRecompensa(d.recompensa(), FidelidadeServicoAplicacao.AcaoDoCatalogo.EXCLUIR); return null; });
        assertEquals(original, resgatar(d, "r1"));
        assertThrows(RegraDeNegocioException.class, () -> resgatar(d, "r2"));
        assertEquals(60, consultar(d).saldo());
    }
    @Test void mesmoPedidoNaoCreditaOutraConta() {
        var a = preparar(0); var b = preparar(0); String pedido = a.cliente()+"-p1";
        credito(a.cliente(), pedido, BigDecimal.TEN, null);
        var erro = assertThrows(RuntimeException.class, () -> credito(b.cliente(), pedido, BigDecimal.TEN, null));
        Throwable causa = erro;
        while (!(causa instanceof SQLException) && causa.getCause() != null) causa = causa.getCause();
        assertInstanceOf(SQLException.class, causa); assertEquals("23505", ((SQLException) causa).getSQLState());
        assertEquals(0, consultar(b).saldo());
        boolean ausente = tx(r -> r.consultarConta(b.cliente()).isEmpty());
        assertTrue(ausente);
    }
}
