package br.edu.cesar.filafood.parte2.restaurante;

import br.edu.cesar.filafood.parte2.mensageria.Topologia;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.Delivery;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

final class ReencaminhadorDePedidos {

    private static final int MAXIMO_DE_TENTATIVAS = 3;

    private ReencaminhadorDePedidos() {}

    static void encaminhar(Connection conexao, String fila, Delivery entrega)
            throws IOException {
        var propriedades = entrega.getProperties();
        Map<String, Object> cabecalhos = new HashMap<>();
        if (propriedades.getHeaders() != null) {
            cabecalhos.putAll(propriedades.getHeaders());
        }

        Object contador = cabecalhos.get("tentativa");
        int tentativa = contador instanceof Number numero ? numero.intValue() : 1;
        boolean chegouAoLimite = tentativa >= MAXIMO_DE_TENTATIVAS;
        String destino = chegouAoLimite ? Topologia.filaDeErro(fila) : Topologia.filaDeRetry(fila);
        cabecalhos.put("tentativa", chegouAoLimite ? tentativa : tentativa + 1);

        var novaPublicacao = propriedades.builder()
                .headers(cabecalhos)
                .deliveryMode(2)
                .build();

        try (var canal = conexao.createChannel()) {
            var devolvida = new AtomicBoolean();
            canal.confirmSelect();
            canal.addReturnListener(retorno -> devolvida.set(true));
            canal.basicPublish("", destino, true, novaPublicacao, entrega.getBody());
            canal.waitForConfirmsOrDie(5000);

            if (devolvida.get()) {
                throw new IOException("Mensagem sem fila de destino: " + destino);
            }
        } catch (TimeoutException erro) {
            throw new IOException("O RabbitMQ não confirmou o encaminhamento.", erro);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrompido ao encaminhar o pedido.", erro);
        }

        System.out.printf("[restaurante] pedido=%s tentativa=%d destino=%s%n",
                propriedades.getMessageId(), tentativa, destino);
    }
}