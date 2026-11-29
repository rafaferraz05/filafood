package br.edu.cesar.filafood.parte2.central;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import br.edu.cesar.filafood.parte2.mensageria.MensagemDoPedido;
import br.edu.cesar.filafood.parte2.mensageria.Topologia;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.GetResponse;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.utility.MountableFile;

/** A central de ponta a ponta: HTTP real, Postgres real e RabbitMQ real. */
class CentralIntegracaoTest {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withCopyFileToContainer(
                    MountableFile.forHostPath(Path.of("..", "db", "001_schema.sql")),
                    "/docker-entrypoint-initdb.d/001_schema.sql")
            .withStartupTimeout(Duration.ofMinutes(3));
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4.1-management")
            .withStartupTimeout(Duration.ofMinutes(3));

    private static HikariDataSource banco;
    private static Connection rabbit;
    private static ApiHttp api;
    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeAll
    static void subir() throws Exception {
        POSTGRES.start();
        RABBIT.start();
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(POSTGRES.getJdbcUrl());
        config.setUsername(POSTGRES.getUsername());
        config.setPassword(POSTGRES.getPassword());
        banco = new HikariDataSource(config);

        ConnectionFactory fabrica = new ConnectionFactory();
        fabrica.setHost(RABBIT.getHost());
        fabrica.setPort(RABBIT.getAmqpPort());
        fabrica.setUsername(RABBIT.getAdminUsername());
        fabrica.setPassword(RABBIT.getAdminPassword());
        rabbit = fabrica.newConnection("teste-central");

        Roteador roteador = new Roteador(List.of("centro", "boaviagem"));
        try (Channel canal = rabbit.createChannel()) {
            Topologia.declarar(canal, roteador.filas());
        }
        var publicador = new PublicadorRabbitMQ(rabbit, 4, Duration.ofSeconds(5));
        api = new ApiHttp(0, new ServicoDePedidos(banco, roteador, publicador));
        api.iniciar();
    }

    @AfterAll
    static void derrubar() throws Exception {
        api.close();
        if (rabbit.isOpen()) {
            rabbit.close();
        }
        banco.close();
    }

    @Test
    void postGravaEnviadoEDeixaAMensagemNaFilaDaRegiao() throws Exception {
        var resposta = post("{\"id\":\"e2e-1\",\"cliente\":\"Ana\",\"regiao\":\"Boa Viagem\","
                + "\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}");

        assertEquals(202, resposta.statusCode(), resposta.body());
        assertEquals("ENVIADO", estadoNoBanco("e2e-1"));
        try (Channel canal = rabbit.createChannel()) {
            GetResponse mensagem = canal.basicGet("pedidos.boaviagem", true);
            assertNotNull(mensagem);
            assertEquals("e2e-1", MensagemDoPedido.deBytes(mensagem.getBody()).id());
            assertEquals(2, mensagem.getProps().getDeliveryMode());
        }
        assertEquals(200, get("/saude").statusCode());
    }

    private HttpResponse<String> post(String corpo) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + api.porta() + "/pedidos"))
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String caminho) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + api.porta() + caminho)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static String estadoNoBanco(String id) throws Exception {
        try (var c = banco.getConnection(); Statement s = c.createStatement();
                ResultSet rs = s.executeQuery("SELECT estado FROM pedidos WHERE id = '" + id + "'")) {
            return rs.next() ? rs.getString(1) : null;
        }
    }
}
