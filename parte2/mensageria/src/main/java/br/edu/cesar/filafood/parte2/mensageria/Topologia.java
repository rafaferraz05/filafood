package br.edu.cesar.filafood.parte2.mensageria;

import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Filas do RabbitMQ, declaradas da mesma forma por quem publica (central) e por quem consome
 * (restaurante). A declaração é idempotente: o primeiro a subir cria, o segundo confirma.
 * Se os argumentos divergirem, o broker recusa (PRECONDITION_FAILED); por isso eles moram só
 * aqui.
 *
 * <p>Uma fila por região, {@code pedidos.<região>}, durável. A central publica no exchange
 * padrão, cuja chave de roteamento é o nome da fila.
 *
 * <p>Frente B: retry (fila com TTL) e DLQ entram em {@link #argumentosDaFila}. Mudar os
 * argumentos de uma fila que já existe exige recriar o volume do RabbitMQ.
 */
public final class Topologia {

    public static final String PREFIXO_DA_FILA = "pedidos.";

    private Topologia() {}

    public static String filaDaRegiao(String regiaoNormalizada) {
        return PREFIXO_DA_FILA + regiaoNormalizada;
    }

    public static void declarar(Channel canal, List<String> filas) throws IOException {
        for (String fila : filas) {
            canal.queueDeclare(fila, true, false, false, argumentosDaFila(fila));
        }
    }

    static Map<String, Object> argumentosDaFila(String fila) {
        return Map.of();
    }
}
