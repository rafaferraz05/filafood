package br.edu.cesar.filafood.parte2.central;

import static org.junit.jupiter.api.Assertions.*;
import br.edu.cesar.filafood.parte2.persistencia.Pedidos;
import com.zaxxer.hikari.*;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;

/** Banco real em schema temporário isolado; informe P2_TEST_JDBC_URL para executar. */
class CancelamentoHttpTest {
    static HikariDataSource banco;
    static String url, usuario, senha, schema;
    ApiHttp api;
    AtomicInteger publicacoes;
    final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @BeforeAll static void prepararBanco() throws Exception {
        url = System.getenv("P2_TEST_JDBC_URL");
        Assumptions.assumeTrue(url != null && !url.isBlank(), "Defina P2_TEST_JDBC_URL para testar HTTP e PostgreSQL reais.");
        usuario = System.getenv().getOrDefault("P2_TEST_DB_USER", "postgres");
        senha = System.getenv().getOrDefault("P2_TEST_DB_PASSWORD", "");
        schema = "teste_cancelamento_" + UUID.randomUUID().toString().replace("-", "");
        try (var c = DriverManager.getConnection(url, usuario, senha); var s = c.createStatement()) {
            s.execute("CREATE SCHEMA " + schema); s.execute("SET search_path TO " + schema);
            String schemaSql = Files.readString(Path.of("..", "db", "001_schema.sql"))
                    .lines().filter(linha -> !linha.stripLeading().startsWith("--"))
                    .collect(java.util.stream.Collectors.joining("\n"));
            for (String sql : schemaSql.split(";"))
                if (!sql.isBlank()) s.execute(sql);
        }
        HikariConfig config = new HikariConfig(); config.setJdbcUrl(url); config.setUsername(usuario);
        config.setPassword(senha); config.setSchema(schema); config.setMaximumPoolSize(5);
        config.setConnectionTimeout(5000); config.setConnectionInitSql("SET statement_timeout = '8s'");
        banco = new HikariDataSource(config);
    }
    @AfterAll static void limparBanco() throws Exception {
        if (banco != null) banco.close();
            if (schema != null && schema.matches("teste_cancelamento_[a-f0-9]{32}"))
                try (var c = DriverManager.getConnection(url, usuario, senha); var s = c.createStatement()) {
                    s.execute("DROP SCHEMA " + schema + " CASCADE");
                }
    }
    @BeforeEach void abrirApi() throws Exception {
        executar("DELETE FROM pedidos");
        publicacoes = new AtomicInteger();
        api = new ApiHttp(0, new ServicoDePedidos(banco, new Roteador(List.of("centro")),
                (fila, pedido) -> publicacoes.incrementAndGet()));
        api.iniciar();
    }
    @AfterEach void fecharApi() { if (api != null) api.close(); }
    HttpResponse<String> requisicao(String metodo, String caminho, String json) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + api.porta() + caminho))
                .timeout(Duration.ofSeconds(15)).header("Content-Type", "application/json")
                .method(metodo, HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
    }
    void criar(String id) throws Exception {
        assertEquals(202, requisicao("POST", "/pedidos", "{\"id\":\""+id+"\",\"cliente\":\"Ana\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}").statusCode());
    }
    HttpResponse<String> cancelar(String id) throws Exception {
        return requisicao("POST", "/pedidos/" + id + "/cancelar", "{\"motivo\":\"Desisti\"}");
    }
    static void executar(String sql) throws Exception {
        try (var c = banco.getConnection(); var s = c.createStatement()) { s.execute(sql); }
    }
    static String valor(String coluna, String id) throws Exception {
        try (var c = banco.getConnection(); var ps = c.prepareStatement("SELECT " + coluna + " FROM pedidos WHERE id = ?")) {
            ps.setString(1,id); try(var rs=ps.executeQuery()) { return rs.next()?rs.getString(1):null; }
        }
    }
    @Test void cancelaPedidoCriadoPelaApiSemNovaMensagemERepeticaoPreservaMotivo() throws Exception {
        criar("p1"); assertEquals(200, cancelar("p1").statusCode());
        assertEquals("CANCELADO", valor("estado","p1")); assertEquals("Desisti", valor("motivo","p1"));
        var repetida = requisicao("POST","/pedidos/p1/cancelar","{\"motivo\":\"Outro motivo\"}");
        assertEquals(200,repetida.statusCode()); assertTrue(repetida.body().contains("\"jaCancelado\":true"));
        assertEquals("Desisti",valor("motivo","p1")); assertEquals(1,publicacoes.get());
        assertTrue(requisicao("GET","/pedidos/p1","").body().contains("CANCELADO"));
    }
    @Test void inexistenteDevolve404() throws Exception { assertEquals(404,cancelar("ausente").statusCode()); }
    @Test void preparoEEstadosFinaisRecusamCancelamento() throws Exception {
        for (String estado:List.of("EM_PREPARO","CONCLUIDO","RECUSADO")) {
            criar(estado); executar("UPDATE pedidos SET estado='"+estado+"', motivo='original' WHERE id='"+estado+"'");
            assertEquals(409,cancelar(estado).statusCode()); assertEquals(estado,valor("estado",estado));
            assertEquals("original",valor("motivo",estado));
        }
    }
    @Test void entradasInvalidasNaoAlteramPedido() throws Exception {
        criar("p1");
        for(String corpo:List.of("", "{", "null", "[]", "{}", "{\"motivo\":null}", "{\"motivo\":123}",
                "{\"motivo\":\"  \"}", "{\"motivo\":\""+"x".repeat(201)+"\"}", "{\"motivo\":\"ok\"} {}"))
            assertEquals(400,requisicao("POST","/pedidos/p1/cancelar",corpo).statusCode(),corpo);
        assertEquals(400,cancelar("x".repeat(41)).statusCode());
        assertEquals(400,cancelar("%20").statusCode()); assertEquals("ENVIADO",valor("estado","p1"));
    }
    @Test void rotasEMetodosNaoExecutamCancelamentoAcidental() throws Exception {
        criar("p1");
        var resposta = requisicao("GET","/pedidos/p1/cancelar","");
        assertEquals(405,resposta.statusCode()); assertEquals("POST",resposta.headers().firstValue("Allow").orElseThrow());
        assertEquals(404,requisicao("POST","/pedidos/p1/cancelar/extra","{}").statusCode());
        assertEquals(404,requisicao("POST","/pedidosXYZ","{}").statusCode());
        assertEquals("ENVIADO",valor("estado","p1"));
    }
    @Test void idComMaisLiteralPodeSerCancelado() throws Exception { criar("p+1"); assertEquals(200,cancelar("p+1").statusCode()); }
    @Test void doisCancelamentosSimultaneosSaoIdempotentes() throws Exception {
        criar("p1"); var inicio = new CountDownLatch(1);
        try(var pool = Executors.newFixedThreadPool(2)) {
            Callable<Integer> tarefa = () -> { inicio.await(); return cancelar("p1").statusCode(); };
            var a=pool.submit(tarefa);var b=pool.submit(tarefa);inicio.countDown();
            assertEquals(200,a.get(20,TimeUnit.SECONDS));assertEquals(200,b.get(20,TimeUnit.SECONDS));
        }
        assertEquals("CANCELADO",valor("estado","p1"));assertEquals(1,publicacoes.get());
    }
    @Test void cancelamentoHttpDisputaComPreparoNoBanco() throws Exception {
        criar("p1"); var inicio = new CountDownLatch(1);
        try(var pool = Executors.newFixedThreadPool(2)) {
            var cancelamento=pool.submit(() -> {inicio.await();return cancelar("p1").statusCode();});
            var preparo=pool.submit(() -> {
                inicio.await();try(var c=banco.getConnection()) {
                    c.setAutoCommit(false);boolean mudou=new Pedidos().iniciarPreparo(c,"p1");c.commit();return mudou;
                }
            });
            inicio.countDown();int codigo=cancelamento.get(20,TimeUnit.SECONDS);boolean iniciou=preparo.get(20,TimeUnit.SECONDS);
            assertEquals(iniciou?409:200,codigo);assertEquals(iniciou?"EM_PREPARO":"CANCELADO",valor("estado","p1"));
        }
    }
}
