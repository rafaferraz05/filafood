package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.fila.Destino;
import br.edu.cesar.filafood.dominio.preparo.fila.EstadoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.ItemDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.ItemPedidoJpa;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.PedidoJpa;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.PedidoJpaRepository;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.ProdutoJpa;

/**
 * Persistência da F11 em Postgres real: o nome da estação único na unidade, o pedido na cozinha
 * sobre o registro compartilhado do pedido (prazo, itens e estado vindo das transições) e o alerta
 * único por pedido. Roda com {@code -Pintegracao}; aceita {@code FILAFOOD_IT_JDBC_URL} ou um contêiner.
 */
class PreparoPostgresIT {

    private static SessionFactory fabrica;
    private static PostgreSQLContainer<?> postgres;

    private final PreparoMapper mapeador = new PreparoMapper();
    private final UUID unidade = UUID.randomUUID();

    @BeforeAll
    static void migrarEValidar() {
        String url = System.getenv("FILAFOOD_IT_JDBC_URL");
        String usuario = System.getenv("FILAFOOD_IT_DB_USER");
        String senha = System.getenv("FILAFOOD_IT_DB_PASSWORD");
        if (url == null) {
            postgres = new PostgreSQLContainer<>("postgres:16-alpine");
            postgres.start();
            url = postgres.getJdbcUrl();
            usuario = postgres.getUsername();
            senha = postgres.getPassword();
        }
        Flyway.configure().dataSource(url, usuario, senha).locations("classpath:db/migration").load().migrate();

        fabrica = new Configuration()
                .addAnnotatedClass(PedidoJpa.class)
                .addAnnotatedClass(ItemPedidoJpa.class)
                .addAnnotatedClass(ProdutoJpa.class)
                .addAnnotatedClass(EstacaoPreparoJpa.class)
                .addAnnotatedClass(ConfiguracaoPreparoJpa.class)
                .addAnnotatedClass(AlertaAtrasoJpa.class)
                .setProperty("hibernate.connection.url", url)
                .setProperty("hibernate.connection.username", usuario)
                .setProperty("hibernate.connection.password", senha)
                .setProperty("hibernate.hbm2ddl.auto", "validate")
                .buildSessionFactory();
    }

    @AfterAll
    static void fechar() {
        try {
            if (fabrica != null) {
                fabrica.close();
            }
        } finally {
            if (postgres != null) {
                postgres.close();
            }
        }
    }

    @Test
    void nomeDaEstacaoEUnicoNaUnidadeSemDiferencaDeMaiusculas() {
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            estacoes(sessao).salvar(new EstacaoDePreparo(EstacaoId.novo(), unidade.toString(), "Chapa", 4));
            estacoes(sessao).salvar(new EstacaoDePreparo(EstacaoId.novo(), UUID.randomUUID().toString(), "Chapa", 2));
            sessao.getTransaction().commit();
        }
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            estacoes(sessao).salvar(new EstacaoDePreparo(EstacaoId.novo(), unidade.toString(), "chapa", 1));
            RuntimeException erro = assertThrows(RuntimeException.class, sessao::flush);
            assertTrue(temEstadoSql(erro, "23505"), erro::toString);
            sessao.getTransaction().rollback();
        }
    }

    @Test
    void pedidoNaCozinhaGuardaPrazoEItensELeOEstadoDoRegistroCompartilhado() {
        EstacaoDePreparo chapa = new EstacaoDePreparo(EstacaoId.novo(), unidade.toString(), "Chapa", 4);
        EstacaoDePreparo fritadeira = new EstacaoDePreparo(EstacaoId.novo(), unidade.toString(), "Fritadeira", 2);
        UUID pedidoId = UUID.randomUUID();
        Instant prazo = Instant.now().plus(30, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.SECONDS);
        UUID hamburguer = UUID.randomUUID();
        UUID batata = UUID.randomUUID();
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            estacoes(sessao).salvar(chapa);
            estacoes(sessao).salvar(fritadeira);
            enviarPedido(sessao, pedidoId);
            cozinha(sessao).salvar(new PedidoNaCozinha(pedidoId.toString(), unidade.toString(), Destino.ENTREGA,
                    Instant.now(), prazo, List.of(
                            new ItemDePreparo(hamburguer, UUID.randomUUID().toString(), "Clássico", 2, chapa.id(), "Chapa", 8),
                            new ItemDePreparo(batata, UUID.randomUUID().toString(), "Batata Frita", 1, fritadeira.id(),
                                    "Fritadeira", 6))));
            sessao.getTransaction().commit();
        }

        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            PedidoNaCozinha relido = cozinha(sessao).porId(pedidoId.toString()).orElseThrow();
            assertEquals(EstadoNaCozinha.ENVIADO, relido.estado());
            assertEquals(prazo, relido.prazoPrometido());
            assertEquals(List.of("Clássico", "Batata Frita"), relido.itens().stream().map(ItemDePreparo::nome).toList());
            assertEquals(List.of(pedidoId.toString()),
                    cozinha(sessao).abertosDaUnidade(unidade.toString()).stream().map(PedidoNaCozinha::pedidoId).toList());
            // O início do preparo é escrito pela baixa da F1 no registro compartilhado.
            sessao.find(PedidoJpa.class, pedidoId).mudarEstado("EM_PREPARO");
            sessao.getTransaction().commit();
        }

        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            PedidoNaCozinha emPreparo = cozinha(sessao).porId(pedidoId.toString()).orElseThrow();
            assertEquals(EstadoNaCozinha.EM_PREPARO, emPreparo.estado());
            assertTrue(emPreparo.iniciadoEm().isPresent());
            assertFalse(emPreparo.marcarPronto(batata, fritadeira.id(), Instant.now()));
            cozinha(sessao).salvar(emPreparo);
            sessao.getTransaction().commit();
        }

        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            PedidoNaCozinha relido = cozinha(sessao).porId(pedidoId.toString()).orElseThrow();
            assertEquals(List.of(false, true), relido.itens().stream().map(ItemDePreparo::isPronto).toList());
            assertEquals(16, relido.pendenteNaEstacao(chapa.id()));
            assertEquals(0, relido.pendenteNaEstacao(fritadeira.id()));
            sessao.getTransaction().commit();
        }
    }

    @Test
    void alertaDeAtrasoEUnicoPorPedido() {
        UUID pedidoId = UUID.randomUUID();
        EstacaoId estacao = EstacaoId.novo();
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            enviarPedido(sessao, pedidoId);
            alertas(sessao).salvar(new AlertaDeAtraso(UUID.randomUUID(), pedidoId.toString(), unidade.toString(),
                    Instant.now(), 18, estacao, "Chapa", 61));
            sessao.getTransaction().commit();
        }
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            assertTrue(alertas(sessao).existeParaPedido(pedidoId.toString()));
            assertEquals(1, alertas(sessao).daUnidade(unidade.toString()).size());
            alertas(sessao).salvar(new AlertaDeAtraso(UUID.randomUUID(), pedidoId.toString(), unidade.toString(),
                    Instant.now(), 21, estacao, "Chapa", 61));
            RuntimeException erro = assertThrows(RuntimeException.class, sessao::flush);
            assertTrue(temEstadoSql(erro, "23505"), erro::toString);
            sessao.getTransaction().rollback();
        }
    }

    /** O pedido nasce pelo fluxo da F4; aqui basta o registro compartilhado no estado enviado. */
    private void enviarPedido(Session sessao, UUID pedidoId) {
        sessao.createNativeMutationQuery("insert into pedido (id, unidade_id, estado) values (:id, :unidade, 'ENVIADO')")
                .setParameter("id", pedidoId).setParameter("unidade", unidade).executeUpdate();
    }

    private EstacaoRepositorioJpa estacoes(Session sessao) {
        return new EstacaoRepositorioJpa(repositorio(sessao, EstacaoPreparoJpaRepository.class), mapeador);
    }

    private PedidoNaCozinhaRepositorioJpa cozinha(Session sessao) {
        return new PedidoNaCozinhaRepositorioJpa(repositorio(sessao, PedidoJpaRepository.class), mapeador);
    }

    private AlertaRepositorioJpa alertas(Session sessao) {
        return new AlertaRepositorioJpa(repositorio(sessao, AlertaAtrasoJpaRepository.class), mapeador);
    }

    private static <T> T repositorio(Session sessao, Class<T> tipo) {
        return new JpaRepositoryFactory(sessao).getRepository(tipo);
    }

    private static boolean temEstadoSql(Throwable erro, String estadoSql) {
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql && estadoSql.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
