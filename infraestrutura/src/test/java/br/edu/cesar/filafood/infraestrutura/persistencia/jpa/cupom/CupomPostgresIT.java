package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.cupom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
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

import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;
import br.edu.cesar.filafood.dominio.cupom.cupom.DadosDoCupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.TipoDeCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupom;

/**
 * Persistência da F10 em Postgres real: o cupom com unidades e teto, o bloqueio do cupom durante a
 * aplicação (limites da RN 3 sob concorrência) e o uso único por pedido. Roda com {@code -Pintegracao};
 * aceita o banco de {@code FILAFOOD_IT_JDBC_URL} ou sobe um contêiner.
 */
class CupomPostgresIT {

    private static final String UNIDADE = "00000000-0000-0000-0000-000000000001";
    private static final String OUTRA_UNIDADE = "00000000-0000-0000-0000-000000000002";

    private static SessionFactory fabrica;
    private static PostgreSQLContainer<?> postgres;

    private final CupomMapper mapeador = new CupomMapper();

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
                .addAnnotatedClass(CupomJpa.class)
                .addAnnotatedClass(UsoCupomJpa.class)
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
    void gravaEReleOCupomComUnidadesTetoEPrimeiroPedido() {
        Cupom cupom = cupomNovo();
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            cupons(sessao).salvar(cupom);
            sessao.getTransaction().commit();
        }
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            Cupom relido = cupons(sessao).porCodigo(cupom.codigo()).orElseThrow();
            assertEquals(cupom.dados(), relido.dados());
            assertTrue(relido.isAtivo());
            sessao.getTransaction().commit();
        }
    }

    @Test
    void aplicacaoBloqueiaOCupomAteOCommitParaOsLimitesNaoEstourarem() {
        Cupom cupom = cupomNovo();
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            cupons(sessao).salvar(cupom);
            sessao.getTransaction().commit();
        }
        try (Session primeiro = fabrica.openSession(); Session segundo = fabrica.openSession()) {
            primeiro.beginTransaction();
            cupons(primeiro).porCodigoParaAplicar(cupom.codigo()).orElseThrow();

            segundo.beginTransaction();
            segundo.createNativeMutationQuery("set local lock_timeout = '500ms'").executeUpdate();
            // 55P03 é lock_not_available: o segundo pedido espera o primeiro gravar o uso.
            RuntimeException erro = assertThrows(RuntimeException.class,
                    () -> cupons(segundo).porCodigoParaAplicar(cupom.codigo()));
            assertTrue(temEstadoSql(erro, "55P03"), erro::toString);
            segundo.getTransaction().rollback();
            primeiro.getTransaction().commit();
        }
    }

    @Test
    void pedidoTemNoMaximoUmUsoDeCupomELiberarTiraOUsoDosLimites() {
        Cupom cupom = cupomNovo();
        String pedido = UUID.randomUUID().toString();
        String cliente = UUID.randomUUID().toString();
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            cupons(sessao).salvar(cupom);
            usos(sessao).salvar(new UsoDoCupom(UUID.randomUUID(), cupom.id(), pedido, cliente, Instant.now()));
            sessao.getTransaction().commit();
        }
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            usos(sessao).salvar(new UsoDoCupom(UUID.randomUUID(), cupom.id(), pedido, cliente, Instant.now()));
            RuntimeException erro = assertThrows(RuntimeException.class, sessao::flush);
            assertTrue(temEstadoSql(erro, "23505"), erro::toString);
            sessao.getTransaction().rollback();
        }
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            var usos = usos(sessao);
            assertEquals(1, usos.ativosDoCupom(cupom.id()));
            assertEquals(1, usos.ativosDoCliente(cupom.id(), cliente));
            UsoDoCupom uso = usos.porPedido(pedido).orElseThrow();
            uso.liberar(Instant.now());
            usos.salvar(uso);
            sessao.getTransaction().commit();
        }
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            assertEquals(0, usos(sessao).ativosDoCupom(cupom.id()));
            assertTrue(usos(sessao).porPedido(pedido).orElseThrow().liberadoEm().isPresent());
            sessao.getTransaction().commit();
        }
    }

    private static Cupom cupomNovo() {
        String codigo = "IT" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        LocalDate hoje = LocalDate.now();
        return new Cupom(CupomId.novo(), new DadosDoCupom(codigo, TipoDeCupom.PERCENTUAL, new BigDecimal("15.00"), hoje,
                hoje.plusDays(30), new BigDecimal("30.00"), 100, 1, Set.of(UNIDADE, OUTRA_UNIDADE),
                new BigDecimal("8.00"), true));
    }

    private CupomRepositorioJpa cupons(Session sessao) {
        return new CupomRepositorioJpa(new JpaRepositoryFactory(sessao).getRepository(CupomJpaRepository.class),
                mapeador);
    }

    private UsoDoCupomRepositorioJpa usos(Session sessao) {
        return new UsoDoCupomRepositorioJpa(new JpaRepositoryFactory(sessao).getRepository(UsoCupomJpaRepository.class),
                mapeador);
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
