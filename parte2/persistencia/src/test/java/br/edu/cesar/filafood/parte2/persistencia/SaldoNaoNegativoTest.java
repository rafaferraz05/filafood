package br.edu.cesar.filafood.parte2.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** O CHECK (saldo >= 0) protege o estoque mesmo de quem não usa a baixa condicional. */
class SaldoNaoNegativoTest extends BancoDeTeste {

    private static final String CHECK_VIOLATION = "23514";

    @BeforeEach
    void estoqueInicial() throws SQLException {
        executar("DELETE FROM estoque");
        executar("INSERT INTO estoque (insumo, saldo) VALUES ('Pao', 10), ('Carne', 10)");
    }

    @Test
    void updateSemCondicaoQueDeixariaSaldoNegativoERejeitadoPeloBanco() throws SQLException {
        SQLException erro = assertThrows(SQLException.class,
                () -> executar("UPDATE estoque SET saldo = saldo - 11 WHERE insumo = 'Pao'"));

        assertEquals(CHECK_VIOLATION, erro.getSQLState());
        assertEquals(10, saldo("Pao"));
    }

    @Test
    void violacaoDesfazATransacaoInteira() throws SQLException {
        try (Connection c = conectar(); Statement s = c.createStatement()) {
            c.setAutoCommit(false);
            s.executeUpdate("UPDATE estoque SET saldo = saldo - 1 WHERE insumo = 'Carne'");

            SQLException erro = assertThrows(SQLException.class,
                    () -> s.executeUpdate("UPDATE estoque SET saldo = saldo - 11 WHERE insumo = 'Pao'"));
            assertEquals(CHECK_VIOLATION, erro.getSQLState());
            c.rollback();
        }

        assertEquals(10, saldo("Carne"), "a baixa anterior da mesma transação também é desfeita");
        assertEquals(10, saldo("Pao"));
    }

    @Test
    void naoAceitaCadastrarInsumoComSaldoNegativo() {
        SQLException erro = assertThrows(SQLException.class,
                () -> executar("INSERT INTO estoque (insumo, saldo) VALUES ('Queijo', -1)"));

        assertEquals(CHECK_VIOLATION, erro.getSQLState());
    }

    @Test
    void saldoPodeChegarExatamenteAZero() throws SQLException {
        executar("UPDATE estoque SET saldo = saldo - 10 WHERE insumo = 'Pao'");

        assertEquals(0, saldo("Pao"));
    }
}
