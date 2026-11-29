package br.edu.cesar.filafood.parte2.central;

import br.edu.cesar.filafood.parte2.mensageria.MensagemDoPedido;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ShutdownSignalException;
import java.io.IOException;
import java.time.Duration;
import java.util.Date;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeoutException;

/**
 * Publica no RabbitMQ com as três garantias que a central precisa antes de dar commit:
 *
 * <ol>
 *   <li><b>Publisher confirms</b> ({@code confirmSelect} + {@code waitForConfirmsOrDie}): só
 *       retorna depois que o broker confirmou (ack) que guardou a mensagem. Nack ou timeout
 *       viram {@link IOException}.</li>
 *   <li><b>Mensagem persistente</b> ({@code deliveryMode = 2}) numa fila durável: sobrevive
 *       ao restart do broker. O broker só confirma depois de gravá-la em disco.</li>
 *   <li><b>{@code mandatory = true}</b>: se a fila não existir, o broker devolve a mensagem
 *       (basic.return, que chega antes do ack) em vez de descartá-la em silêncio.</li>
 * </ol>
 *
 * <p>{@link Channel} não é thread-safe e a API atende cada requisição numa virtual thread;
 * por isso há um pool fixo de canais, cada um com no máximo uma mensagem aguardando confirmação.
 * Canal fechado (nack, timeout, queda do broker) é reaberto no próximo uso.
 */
public final class PublicadorRabbitMQ implements PublicadorDePedidos {

    private final Connection conexao;
    private final Duration esperaDaConfirmacao;
    private final BlockingQueue<CanalConfirmado> canais;

    public PublicadorRabbitMQ(Connection conexao, int numeroDeCanais, Duration esperaDaConfirmacao) {
        this.conexao = conexao;
        this.esperaDaConfirmacao = esperaDaConfirmacao;
        this.canais = new ArrayBlockingQueue<>(numeroDeCanais);
        for (int i = 0; i < numeroDeCanais; i++) {
            canais.add(new CanalConfirmado());
        }
    }

    @Override
    public void publicar(String fila, PedidoRecebido pedido) throws IOException {
        CanalConfirmado canal = retirar();
        try {
            canal.publicar(fila, pedido);
        } catch (ShutdownSignalException e) {
            // Broker caiu ou fechou o canal: para a central é só uma publicação que falhou.
            throw new IOException("Conexão com o broker perdida: " + e.getMessage(), e);
        } finally {
            canais.add(canal);
        }
    }

    @Override
    public boolean disponivel() {
        return conexao.isOpen();
    }

    private CanalConfirmado retirar() throws IOException {
        try {
            return canais.take();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrompido esperando um canal livre.", e);
        }
    }

    private final class CanalConfirmado {
        private Channel canal;
        private volatile boolean devolvida;

        void publicar(String fila, PedidoRecebido pedido) throws IOException {
            Channel aberto = abrirSeNecessario();
            devolvida = false;
            var mensagem = new MensagemDoPedido(pedido.id(), pedido.cliente(), pedido.regiao(), pedido.itens());
            AMQP.BasicProperties propriedades = new AMQP.BasicProperties.Builder()
                    .deliveryMode(2)
                    .contentType(MensagemDoPedido.CONTENT_TYPE)
                    .messageId(pedido.id())
                    .timestamp(new Date())
                    .build();

            aberto.basicPublish("", fila, true, propriedades, mensagem.paraBytes());
            try {
                aberto.waitForConfirmsOrDie(esperaDaConfirmacao.toMillis());
            } catch (TimeoutException e) {
                throw new IOException("O broker não confirmou o pedido " + pedido.id()
                        + " em " + esperaDaConfirmacao.toMillis() + " ms.", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrompido esperando a confirmação do broker.", e);
            }
            if (devolvida) {
                throw new IOException("O broker devolveu o pedido " + pedido.id()
                        + ": a fila " + fila + " não existe.");
            }
        }

        private Channel abrirSeNecessario() throws IOException {
            if (canal == null || !canal.isOpen()) {
                canal = conexao.createChannel();
                canal.confirmSelect();
                canal.addReturnListener(retorno -> devolvida = true);
            }
            return canal;
        }
    }
}
