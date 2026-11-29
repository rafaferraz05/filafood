package br.edu.cesar.filafood.parte2.central;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.cesar.filafood.parte2.mensageria.MensagemDoPedido;
import br.edu.cesar.filafood.parte2.mensageria.Topologia;
import br.edu.cesar.filafood.parte2.persistencia.ItemDoPedido;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.GetResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.RabbitMQContainer;

class PublicadorRabbitMQTest {

    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4.1-management")
            .withStartupTimeout(Duration.ofMinutes(3));

    private static final String FILA = Topologia.filaDaRegiao("centro");

    private Connection conexao;
    private PublicadorRabbitMQ publicador;

    @BeforeAll
    static void subirBroker() {
        RABBIT.start();
    }

    @BeforeEach
    void conectar() throws Exception {
        conexao = fabrica().newConnection("teste-publicador");
        try (Channel canal = conexao.createChannel()) {
            Topologia.declarar(canal, List.of(FILA));
            canal.queuePurge(FILA);
        }
        publicador = new PublicadorRabbitMQ(conexao, 4, Duration.ofSeconds(5));
    }

    @AfterEach
    void desconectar() throws Exception {
        if (conexao.isOpen()) {
            conexao.close();
        }
    }

    @Test
    void mensagemConfirmadaEPersistenteComIdEJson() throws Exception {
        publicador.publicar(FILA, pedido("p-1"));

        GetResponse recebida = lerUma();
        assertNotNull(recebida, "a mensagem confirmada está na fila");
        assertEquals(2, recebida.getProps().getDeliveryMode(), "persistente");
        assertEquals("application/json", recebida.getProps().getContentType());
        assertEquals("p-1", recebida.getProps().getMessageId());
        assertEquals(new MensagemDoPedido("p-1", "Ana", "centro", List.of(new ItemDoPedido("Pao", 2))),
                MensagemDoPedido.deBytes(recebida.getBody()));
    }

    @Test
    void filaInexistenteFazAPublicacaoFalhar() {
        IOException erro = assertThrows(IOException.class,
                () -> publicador.publicar("pedidos.olinda", pedido("p-2")));

        assertTrue(erro.getMessage().contains("a fila pedidos.olinda não existe"), erro.getMessage());
    }

    @Test
    void mensagemSobreviveAoRestartDoBroker() throws Exception {
        publicador.publicar(FILA, pedido("p-3"));
        conexao.close();

        reiniciarBroker();

        conexao = fabrica().newConnection("teste-depois-do-restart");
        GetResponse recebida = lerUma();
        assertNotNull(recebida, "fila durável + mensagem persistente: nada se perde no restart");
        assertEquals("p-3", recebida.getProps().getMessageId());
    }

    @Test
    void brokerForaDoArFazAPublicacaoFalharEVoltaSozinhoDepois() throws Exception {
        RABBIT.execInContainer("rabbitmqctl", "stop_app");
        try {
            assertThrows(IOException.class, () -> publicador.publicar(FILA, pedido("p-4")));
        } finally {
            RABBIT.execInContainer("rabbitmqctl", "start_app");
            RABBIT.execInContainer("rabbitmqctl", "await_startup");
        }

        // A conexão do publicador foi derrubada; uma nova conexão volta a publicar normalmente.
        conexao = fabrica().newConnection("teste-volta");
        publicador = new PublicadorRabbitMQ(conexao, 4, Duration.ofSeconds(5));
        publicador.publicar(FILA, pedido("p-5"));
        assertEquals("p-5", lerUma().getProps().getMessageId());
    }

    @Test
    void publicacoesConcorrentesSaoTodasConfirmadas() throws Exception {
        int total = 300;
        try (ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> envios = new ArrayList<>();
            for (int i = 0; i < total; i++) {
                String id = "c-" + i;
                envios.add(threads.submit(() -> {
                    publicador.publicar(FILA, pedido(id));
                    return null;
                }));
            }
            for (Future<?> envio : envios) {
                envio.get();
            }
        }
        try (Channel canal = conexao.createChannel()) {
            assertEquals(total, canal.queueDeclarePassive(FILA).getMessageCount());
        }
    }

    private GetResponse lerUma() throws Exception {
        try (Channel canal = conexao.createChannel()) {
            return canal.basicGet(FILA, true);
        }
    }

    private static void reiniciarBroker() throws Exception {
        RABBIT.execInContainer("rabbitmqctl", "stop_app");
        RABBIT.execInContainer("rabbitmqctl", "start_app");
        RABBIT.execInContainer("rabbitmqctl", "await_startup");
    }

    private static ConnectionFactory fabrica() {
        ConnectionFactory fabrica = new ConnectionFactory();
        fabrica.setHost(RABBIT.getHost());
        fabrica.setPort(RABBIT.getAmqpPort());
        fabrica.setUsername(RABBIT.getAdminUsername());
        fabrica.setPassword(RABBIT.getAdminPassword());
        // Nos testes a reconexão automática atrapalharia: queremos ver a falha.
        fabrica.setAutomaticRecoveryEnabled(false);
        return fabrica;
    }

    private static PedidoRecebido pedido(String id) {
        return new PedidoRecebido(id, "Ana", "centro", List.of(new ItemDoPedido("Pao", 2)));
    }
}
