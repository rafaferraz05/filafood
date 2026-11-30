package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.entrega;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import jakarta.persistence.PersistenceException;

import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.ItemPedidoJpa;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.PedidoJpa;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.ProdutoJpa;

/** Migração e concorrência da F2 em Postgres real. Roda com {@code -Pintegracao}. */
@Testcontainers
class EsquemaDaEntregaIT {

    private static final UUID ENTREGA_EM_ROTA = UUID.fromString("00000000-0000-0000-0000-000000000803");

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static SessionFactory fabrica;

    @BeforeAll
    static void prepararBancoEMapeamento() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration", "classpath:db/seed")
                .load()
                .migrate();

        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(PedidoJpa.class);
        configuracao.addAnnotatedClass(ItemPedidoJpa.class);
        configuracao.addAnnotatedClass(ProdutoJpa.class);
        configuracao.addAnnotatedClass(EntregadorJpa.class);
        configuracao.addAnnotatedClass(ZonaEntregaJpa.class);
        configuracao.addAnnotatedClass(EntregaJpa.class);
        configuracao.addAnnotatedClass(TransicaoEntregaJpa.class);
        configuracao.setProperty("hibernate.connection.url", POSTGRES.getJdbcUrl());
        configuracao.setProperty("hibernate.connection.username", POSTGRES.getUsername());
        configuracao.setProperty("hibernate.connection.password", POSTGRES.getPassword());
        configuracao.setProperty("hibernate.hbm2ddl.auto", "validate");
        configuracao.setProperty("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect");
        fabrica = configuracao.buildSessionFactory();
    }

    @AfterAll
    static void fechar() {
        if (fabrica != null) {
            fabrica.close();
        }
    }

    @Test
    void migraESchemaDaEntregaComOsIndicesDeInvariante() throws Exception {
        try (Connection conexao = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword()); Statement comando = conexao.createStatement()) {
            for (String tabela : new String[] { "entregador", "entregador_zona", "zona_entrega", "entrega",
                    "transicao_entrega" }) {
                try (ResultSet resultado = comando.executeQuery(
                        "select to_regclass('public." + tabela + "')")) {
                    resultado.next();
                    assertNotNull(resultado.getString(1), "tabela ausente: " + tabela);
                }
            }
            try (ResultSet resultado = comando.executeQuery(
                    "select indexname from pg_indexes where schemaname = 'public' and indexname = 'uk_entrega_ativa_pedido'")) {
                assertTrue(resultado.next(), "faltou o índice único de entrega ativa por pedido");
            }
        }
    }

    @Test
    void lockOtimistaImpedeSobrescreverAMesmaEntrega() {
        try (Session primeira = fabrica.openSession(); Session segunda = fabrica.openSession()) {
            primeira.beginTransaction();
            segunda.beginTransaction();
            EntregaJpa daPrimeira = primeira.find(EntregaJpa.class, ENTREGA_EM_ROTA);
            EntregaJpa daSegunda = segunda.find(EntregaJpa.class, ENTREGA_EM_ROTA);

            daPrimeira.atualizar("FALHA", daPrimeira.taxa(), daPrimeira.entregador(), daPrimeira.recebedor(),
                    "PROBLEMA_NO_TRANSPORTE", "fechamento concorrente A");
            primeira.getTransaction().commit();

            daSegunda.atualizar("ENTREGUE", daSegunda.taxa(), daSegunda.entregador(), "Maria",
                    null, null);
            assertThrows(PersistenceException.class, () -> segunda.getTransaction().commit());
        }
    }
}