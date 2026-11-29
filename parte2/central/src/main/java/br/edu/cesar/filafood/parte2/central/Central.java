package br.edu.cesar.filafood.parte2.central;

import br.edu.cesar.filafood.parte2.mensageria.Topologia;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.time.Duration;
import java.util.Arrays;

/**
 * Ponto de entrada da central. Toda a configuração vem do ambiente, com valores padrão que
 * funcionam no docker-compose da Parte 2 sem .env.
 *
 * <pre>
 * CENTRAL_PORTA      8080
 * REGIOES            centro,boaviagem
 * DB_URL             jdbc:postgresql://localhost:5432/filafood
 * DB_USER            filafood
 * DB_PASSWORD        filafood
 * RABBITMQ_HOST      localhost
 * RABBITMQ_PORTA     5672
 * RABBITMQ_USUARIO   guest
 * RABBITMQ_SENHA     guest
 * </pre>
 */
public final class Central {

    private static final int CANAIS_DE_PUBLICACAO = 16;
    private static final Duration ESPERA_DA_CONFIRMACAO = Duration.ofSeconds(5);
    private static final int TENTATIVAS_DE_CONEXAO = 30;

    private Central() {}

    public static void main(String[] args) throws Exception {
        Roteador roteador = new Roteador(Arrays.stream(ambiente("REGIOES", "centro,boaviagem").split(","))
                .map(String::strip).toList());

        HikariDataSource banco = abrirBanco();
        Connection rabbit = conectarAoBroker();
        try (Channel canal = rabbit.createChannel()) {
            Topologia.declarar(canal, roteador.filas());
        }

        var publicador = new PublicadorRabbitMQ(rabbit, CANAIS_DE_PUBLICACAO, ESPERA_DA_CONFIRMACAO);
        var api = new ApiHttp(Integer.parseInt(ambiente("CENTRAL_PORTA", "8080")),
                new ServicoDePedidos(banco, roteador, publicador));
        api.iniciar();
        System.out.println("[central] ouvindo na porta " + api.porta() + "; filas " + roteador.filas());

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("[central] encerrando");
            api.close();
            try {
                rabbit.close();
            } catch (Exception ignorada) {
                // já estamos saindo
            }
            banco.close();
        }));
    }

    private static HikariDataSource abrirBanco() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(ambiente("DB_URL", "jdbc:postgresql://localhost:5432/filafood"));
        config.setUsername(ambiente("DB_USER", "filafood"));
        config.setPassword(ambiente("DB_PASSWORD", "filafood"));
        config.setMaximumPoolSize(16);
        // Espera o Postgres por até 60 s na subida em vez de falhar na primeira tentativa.
        config.setInitializationFailTimeout(Duration.ofSeconds(60).toMillis());
        return new HikariDataSource(config);
    }

    private static Connection conectarAoBroker() throws Exception {
        ConnectionFactory fabrica = new ConnectionFactory();
        fabrica.setHost(ambiente("RABBITMQ_HOST", "localhost"));
        fabrica.setPort(Integer.parseInt(ambiente("RABBITMQ_PORTA", "5672")));
        fabrica.setUsername(ambiente("RABBITMQ_USUARIO", "guest"));
        fabrica.setPassword(ambiente("RABBITMQ_SENHA", "guest"));
        // Reconecta e recria os canais sozinho se o broker cair depois da subida.
        fabrica.setAutomaticRecoveryEnabled(true);
        fabrica.setNetworkRecoveryInterval(2000);

        for (int tentativa = 1; ; tentativa++) {
            try {
                return fabrica.newConnection("central");
            } catch (Exception e) {
                if (tentativa == TENTATIVAS_DE_CONEXAO) {
                    throw e;
                }
                System.out.println("[central] broker indisponível (" + e.getMessage()
                        + "), tentativa " + tentativa + "/" + TENTATIVAS_DE_CONEXAO);
                Thread.sleep(2000);
            }
        }
    }

    static String ambiente(String nome, String padrao) {
        String valor = System.getenv(nome);
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}
