package br.edu.cesar.filafood.parte2.mensageria;

import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Define as filas do RabbitMQ usadas pela Central e pelo Restaurante.
 * Os dois serviços usam a mesma declaração, então qualquer um pode subir primeiro.
 *
 * <p>Cada região tem uma fila principal durável, como {@code pedidos.centro},
 * e duas filas auxiliares. A fila {@code .retry} espera dois segundos antes de
 * devolver a mensagem à fila principal. A fila {@code .dlq} guarda as mensagens
 * que o Restaurante encaminha após a terceira tentativa falhar.
 *
 * <p>A fila de retry usa quorum com encaminhamento {@code at-least-once}.
 * O RabbitMQ mantém a mensagem na fila de retry até confirmar que ela foi
 * aceita na fila principal.
 */
public final class Topologia {

    public static final String PREFIXO_DA_FILA = "pedidos.";

    private Topologia() {}

    public static String filaDaRegiao(String regiaoNormalizada) {
        return PREFIXO_DA_FILA + regiaoNormalizada;
    }

    public static String filaDeRetry(String fila) {
    return fila + ".retry";
}

public static String filaDeErro(String fila) {
    return fila + ".dlq";
}

public static void declarar(Channel canal, List<String> filas) throws IOException {
    for (String fila : filas) {
        canal.queueDeclare(fila, true, false, false, Map.of());
        canal.queueDeclare(filaDeErro(fila), true, false, false, Map.of());
        canal.queueDeclare(filaDeRetry(fila), true, false, false, Map.of(
                "x-queue-type", "quorum",
                "x-message-ttl", 2000,
                "x-dead-letter-exchange", "",
                "x-dead-letter-routing-key", fila,
                "x-dead-letter-strategy", "at-least-once",
                "x-overflow", "reject-publish"
        ));
    }
}
}
