package br.edu.cesar.filafood.parte2.restaurante;

import br.edu.cesar.filafood.parte2.mensageria.MensagemDoPedido;
import br.edu.cesar.filafood.parte2.mensageria.Topologia;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.Delivery;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;

public final class Restaurante {

    private Restaurante() {}

    public static void main(String[] args) throws Exception {
        var atraso = new AtrasoPreparo(ambiente("ATRASO_PREPARO_MS", "0"));
        HikariConfig banco = new HikariConfig();
        banco.setJdbcUrl(ambiente("DB_URL", "jdbc:postgresql://localhost:5432/filafood"));
        banco.setUsername(ambiente("DB_USER", "filafood"));
        banco.setPassword(ambiente("DB_PASSWORD", "filafood"));

        ConnectionFactory broker = new ConnectionFactory();
        broker.setHost(ambiente("RABBITMQ_HOST", "localhost"));
        broker.setPort(Integer.parseInt(ambiente("RABBITMQ_PORTA", "5672")));
        broker.setUsername(ambiente("RABBITMQ_USUARIO", "guest"));
        broker.setPassword(ambiente("RABBITMQ_SENHA", "guest"));
        broker.setAutomaticRecoveryEnabled(true);

        List<String> filas = Arrays.stream(ambiente("REGIOES", "centro,boaviagem").split(","))
                .map(Restaurante::normalizarRegiao)
                .filter(regiao -> !regiao.isEmpty())
                .distinct()
                .map(Topologia::filaDaRegiao)
                .toList();

        try (var fonteDeDados = new HikariDataSource(banco);
                var conexaoRabbit = broker.newConnection("restaurante")) {
            try (var canalTopologia = conexaoRabbit.createChannel()) {
                Topologia.declarar(canalTopologia, filas);
            }

            var consumidor = new EsperaPeloPedido(new ConsumidorDePedidos(fonteDeDados));
            var falhaSimulada = new FalhaSimulada(
                    Integer.parseInt(ambiente("FALHAR_APOS_N", "0")));

            for (String fila : filas) {
                var canal = conexaoRabbit.createChannel();
                canal.basicQos(1);
                canal.basicConsume(
                        fila,
                        false,
                        (tag, entrega) -> receber(canal, consumidor, fila, entrega, falhaSimulada, atraso),
                        tag -> System.err.println("[restaurante] Consumo cancelado na fila " + fila)
                );
                System.out.println("[restaurante] Consumindo " + fila);
            }

            new CountDownLatch(1).await();
        }
    }

    static void receber(Channel canal, EsperaPeloPedido consumidor,
            String fila, Delivery entrega, FalhaSimulada falhaSimulada) throws IOException {
        receber(canal, consumidor, fila, entrega, falhaSimulada, new AtrasoPreparo("0"));
    }

    static void receber(Channel canal, EsperaPeloPedido consumidor,
            String fila, Delivery entrega, FalhaSimulada falhaSimulada, AtrasoPreparo atraso) throws IOException {
        long tag = entrega.getEnvelope().getDeliveryTag();
        String id = entrega.getProperties().getMessageId();
        boolean reentrega = entrega.getEnvelope().isRedeliver();

        System.out.printf("[restaurante] pedido=%s redelivered=%s%n", id, reentrega);

        ConsumidorDePedidos.Resultado resultado;
        try {
            var mensagem = MensagemDoPedido.deBytes(entrega.getBody());
            atraso.aguardar(mensagem.id());
            resultado = consumidor.processar(mensagem);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            // Interrupção não é falha do pedido: devolve a mesma mensagem sem incrementar tentativa.
            canal.basicNack(tag, false, true);
            System.err.printf("[restaurante] pedido=%s espera interrompida; requeue%n", id);
            return;
        } catch (SQLException | RuntimeException erro) {
            if (FalhaDeConexaoBanco.identificar(erro)) {
                System.err.printf("[restaurante] pedido=%s banco indisponivel; requeue sem incrementar tentativa%n", id);
                recolocarNaFila(canal, tag);
                return;
            }
            System.err.printf("[restaurante] pedido=%s falhou: %s%n", id, erro.getMessage());
            encaminharFalha(canal, fila, entrega);
            return;
        } catch (IOException erro) {
            System.err.printf("[restaurante] pedido=%s falhou: %s%n", id, erro.getMessage());
            encaminharFalha(canal, fila, entrega);
            return;
        }

        if (resultado == ConsumidorDePedidos.Resultado.PEDIDO_NAO_VISIVEL) {
            System.out.printf("[restaurante] pedido=%s ainda não visível após 5 tentativas locais; encaminhando ao retry/DLQ%n", id);
            encaminharFalha(canal, fila, entrega);
            return;
        }

        if (resultado == ConsumidorDePedidos.Resultado.CONCLUIDO
                || resultado == ConsumidorDePedidos.Resultado.RECUSADO) {
            falhaSimulada.aposCommit(id);
        }
        canal.basicAck(tag, false);
        System.out.printf("[restaurante] pedido=%s resultado=%s ACK enviado%n", id, resultado);
    }

    private static void encaminharFalha(Channel canal, String fila, Delivery entrega)
            throws IOException {
        long tag = entrega.getEnvelope().getDeliveryTag();
        try {
            ReencaminhadorDePedidos.encaminhar(canal.getConnection(), fila, entrega);
        } catch (IOException | RuntimeException erro) {
            System.err.printf("[restaurante] Falha no encaminhamento do pedido=%s: %s%n",
                    entrega.getProperties().getMessageId(), erro.getMessage());
            recolocarNaFila(canal, tag);
            return;
        }

        canal.basicAck(tag, false);
    }

    private static void recolocarNaFila(Channel canal, long tag) throws IOException {
        try {
            Thread.sleep(250);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            // Mesmo interrompido, devolve a entrega antes de sair do callback.
        }
        canal.basicNack(tag, false, true);
    }

    private static String normalizarRegiao(String regiao) {
        return Normalizer.normalize(regiao, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }

    private static String ambiente(String nome, String padrao) {
        String valor = System.getenv(nome);
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}
