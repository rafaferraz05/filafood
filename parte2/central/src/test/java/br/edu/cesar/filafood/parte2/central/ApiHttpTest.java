package br.edu.cesar.filafood.parte2.central;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

class ApiHttpTest {

    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withCopyFileToContainer(
                    MountableFile.forHostPath(Path.of("..", "db", "001_schema.sql")),
                    "/docker-entrypoint-initdb.d/001_schema.sql")
            .withStartupTimeout(Duration.ofMinutes(3));

    private static HikariDataSource banco;

    private final PublicadorFalso publicador = new PublicadorFalso();
    private final HttpClient http = HttpClient.newHttpClient();
    private ApiHttp api;

    @BeforeAll
    static void subirBanco() {
        POSTGRES.start();
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(POSTGRES.getJdbcUrl());
        config.setUsername(POSTGRES.getUsername());
        config.setPassword(POSTGRES.getPassword());
        config.setMaximumPoolSize(10);
        banco = new HikariDataSource(config);
    }

    @AfterAll
    static void fecharBanco() {
        banco.close();
    }

    @BeforeEach
    void subirApi() throws Exception {
        executar("DELETE FROM pedidos");
        var servico = new ServicoDePedidos(banco, new Roteador(List.of("centro", "Boa Viagem")), publicador);
        api = new ApiHttp(0, servico);
        api.iniciar();
    }

    @AfterEach
    void derrubarApi() {
        api.close();
    }

    @Test
    void pedidoValidoEGravadoComoEnviadoEPublicadoNaFilaDaRegiao() throws Exception {
        var resposta = post(pedido("p-1", "centro"));

        assertEquals(202, resposta.statusCode());
        assertTrue(resposta.body().contains("\"estado\":\"ENVIADO\""), resposta.body());
        assertTrue(resposta.body().contains("\"fila\":\"pedidos.centro\""), resposta.body());
        assertEquals("ENVIADO", estadoNoBanco("p-1"));
        assertEquals(List.of("pedidos.centro:p-1"), publicador.publicados);
    }

    @Test
    void regiaoComAcentoEspacoEMaiusculaCaiNaMesmaFila() throws Exception {
        var resposta = post(pedido("p-2", "BOA VIAGEM"));

        assertEquals(202, resposta.statusCode());
        assertEquals(List.of("pedidos.boaviagem:p-2"), publicador.publicados);
    }

    @Test
    void regiaoSemUnidadeERecusadaSemGravarNemPublicar() throws Exception {
        var resposta = post(pedido("p-3", "Olinda"));

        assertEquals(422, resposta.statusCode());
        assertTrue(resposta.body().contains("Nenhuma unidade atende a região olinda."), resposta.body());
        assertEquals(0, contarPedidos());
        assertTrue(publicador.publicados.isEmpty());
    }

    @Test
    void camposInvalidosDevolvem400ComAMensagem() throws Exception {
        assertErro400("{\"cliente\":\"Ana\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}",
                "O id do pedido é obrigatório.");
        assertErro400("{\"id\":\"x\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}",
                "O cliente é obrigatório.");
        assertErro400("{\"id\":\"x\",\"cliente\":\"Ana\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}",
                "A região é obrigatória.");
        assertErro400("{\"id\":\"x\",\"cliente\":\"Ana\",\"regiao\":\"centro\",\"itens\":[]}",
                "O pedido precisa ter ao menos um item.");
        assertErro400("{\"id\":\"x\",\"cliente\":\"Ana\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":0}]}",
                "A quantidade deve ser maior que zero.");
        assertErro400("{\"id\":\"x\",\"cliente\":\"Ana\",\"regiao\":\"centro\",\"itens\":[{\"quantidade\":1}]}",
                "O insumo é obrigatório.");
        assertErro400("{\"id\":\"" + "x".repeat(41) + "\",\"cliente\":\"Ana\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}",
                "O id do pedido deve ter no máximo 40 caracteres.");
        assertErro400("{isto não é json", "JSON inválido.");
        assertEquals(0, contarPedidos());
        assertTrue(publicador.publicados.isEmpty());
    }

    @Test
    void pedidoRepetidoNaoEGravadoNemPublicadoDeNovo() throws Exception {
        assertEquals(202, post(pedido("p-4", "centro")).statusCode());
        var repetido = post(pedido("p-4", "centro"));

        assertEquals(200, repetido.statusCode());
        assertTrue(repetido.body().contains("\"duplicado\":true"), repetido.body());
        assertEquals(1, publicador.publicados.size());
    }

    @Test
    void cinquentaPostsSimultaneosDoMesmoPedidoPublicamUmaVez() throws Exception {
        ExecutorService clientes = Executors.newFixedThreadPool(16);
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<Integer>> status = new ArrayList<>();
            for (int i = 0; i < 50; i++) {
                status.add(clientes.submit(() -> {
                    largada.await();
                    return post(pedido("p-5", "centro")).statusCode();
                }));
            }
            largada.countDown();
            int aceitos = 0;
            int duplicados = 0;
            for (Future<Integer> s : status) {
                int codigo = s.get();
                if (codigo == 202) aceitos++;
                if (codigo == 200) duplicados++;
            }
            assertEquals(1, aceitos);
            assertEquals(49, duplicados);
            assertEquals(List.of("pedidos.centro:p-5"), publicador.publicados);
        } finally {
            clientes.shutdownNow();
        }
    }

    @Test
    void falhaDoBrokerDesfazAGravacaoEDevolve503() throws Exception {
        publicador.falhar = true;
        var resposta = post(pedido("p-6", "centro"));

        assertEquals(503, resposta.statusCode());
        assertEquals(0, contarPedidos(), "sem pedido ENVIADO órfão, sem mensagem na fila");

        publicador.falhar = false;
        assertEquals(202, post(pedido("p-6", "centro")).statusCode(), "o cliente pode tentar de novo");
    }

    @Test
    void consultaDevolveOEstadoAtualDoPedido() throws Exception {
        post(pedido("p-7", "centro"));
        executar("UPDATE pedidos SET estado = 'EM_PREPARO' WHERE id = 'p-7'");

        var resposta = get("/pedidos/p-7");
        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("\"estado\":\"EM_PREPARO\""), resposta.body());
        assertEquals(404, get("/pedidos/nao-existe").statusCode());
    }

    @Test
    void saudeEMetodoErrado() throws Exception {
        assertEquals(200, get("/saude").statusCode());
        assertEquals(405, get("/pedidos").statusCode());
    }

    private void assertErro400(String corpo, String mensagem) throws Exception {
        var resposta = post(corpo);
        assertEquals(400, resposta.statusCode(), corpo);
        assertTrue(resposta.body().contains(mensagem), "esperava '" + mensagem + "' em " + resposta.body());
    }

    private static String pedido(String id, String regiao) {
        return "{\"id\":\"" + id + "\",\"cliente\":\"Ana\",\"regiao\":\"" + regiao + "\","
                + "\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1},{\"insumo\":\"Carne\",\"quantidade\":2}]}";
    }

    private HttpResponse<String> post(String corpo) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + api.porta() + "/pedidos"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String caminho) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + api.porta() + caminho)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static void executar(String sql) throws SQLException {
        try (Connection c = banco.getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    private static int contarPedidos() throws SQLException {
        try (Connection c = banco.getConnection(); Statement s = c.createStatement();
                ResultSet rs = s.executeQuery("SELECT count(*) FROM pedidos")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static String estadoNoBanco(String id) throws SQLException {
        try (Connection c = banco.getConnection(); Statement s = c.createStatement();
                ResultSet rs = s.executeQuery("SELECT estado FROM pedidos WHERE id = '" + id + "'")) {
            rs.next();
            return rs.getString(1);
        }
    }

    /** Registra "fila:id" de cada publicação; com {@code falhar} simula o broker fora do ar. */
    private static final class PublicadorFalso implements PublicadorDePedidos {
        final List<String> publicados = new CopyOnWriteArrayList<>();
        volatile boolean falhar;

        @Override
        public void publicar(String fila, PedidoRecebido pedido) throws IOException {
            if (falhar) {
                throw new IOException("broker fora do ar");
            }
            publicados.add(fila + ":" + pedido.id());
        }
    }
}
