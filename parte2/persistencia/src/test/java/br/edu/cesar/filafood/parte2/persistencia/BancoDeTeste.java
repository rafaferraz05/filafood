package br.edu.cesar.filafood.parte2.persistencia;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * Postgres real (Testcontainers) iniciado com o mesmo schema que o compose monta em
 * /docker-entrypoint-initdb.d, para testar as garantias que vêm do banco e não do Java.
 */
abstract class BancoDeTeste {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withCopyFileToContainer(
                    MountableFile.forHostPath(Path.of("..", "db", "001_schema.sql")),
                    "/docker-entrypoint-initdb.d/001_schema.sql")
            // O padrão é 60 s; com o Docker Desktop recém-iniciado a primeira subida passa disso.
            .withStartupTimeout(Duration.ofMinutes(3));

    static {
        // Um container para todas as classes de teste; o Ryuk o remove no fim da JVM.
        POSTGRES.start();
    }

    static Connection conectar() throws SQLException {
        return DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    static void executar(String sql) throws SQLException {
        try (Connection c = conectar(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    static int saldo(String insumo) throws SQLException {
        try (Connection c = conectar();
                PreparedStatement ps = c.prepareStatement("SELECT saldo FROM estoque WHERE insumo = ?")) {
            ps.setString(1, insumo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Faz o papel do consumidor: abre a transação, commit se deu certo, rollback se não. */
    static boolean emTransacao(OperacaoNaTransacao operacao) throws SQLException {
        try (Connection c = conectar()) {
            c.setAutoCommit(false);
            try {
                boolean ok = operacao.executar(c);
                if (ok) {
                    c.commit();
                } else {
                    c.rollback();
                }
                return ok;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    @FunctionalInterface
    interface OperacaoNaTransacao {
        boolean executar(Connection conexao) throws SQLException;
    }
}
