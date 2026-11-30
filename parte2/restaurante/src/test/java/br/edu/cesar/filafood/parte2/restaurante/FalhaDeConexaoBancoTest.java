package br.edu.cesar.filafood.parte2.restaurante;
import java.sql.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class FalhaDeConexaoBancoTest {
    @Test void reconheceEstadosDeConexaoEDesligamento() {
        for (String estado : new String[]{"08001","08003","08006","08007","57P01","57P02","57P03"})
            assertTrue(FalhaDeConexaoBanco.identificar(new SQLException("offline",estado)),estado);
    }
    @Test void reconheceTiposJdbcSemEstado() {
        for (SQLException erro : new SQLException[]{new SQLTransientConnectionException(),new SQLNonTransientConnectionException(),new SQLRecoverableException()})
            assertTrue(FalhaDeConexaoBanco.identificar(erro));
    }
    @Test void percorreCausaEProximaExcecao() {
        var erro=new SQLException("externo");erro.setNextException(new SQLException("offline","08006"));
        assertTrue(FalhaDeConexaoBanco.identificar(new IllegalStateException(erro)));
    }
    @Test void naoConfundeOutrosErrosComConexao() {
        for(String estado:new String[]{null,"23505","42601","40001","57014","28P01"})
            assertFalse(FalhaDeConexaoBanco.identificar(new SQLException("erro",estado)));
        assertFalse(FalhaDeConexaoBanco.identificar(new SQLTimeoutException()));
    }
    @Test void causaCiclicaNaoTravaClassificador() {
        var a=new RuntimeException();var b=new RuntimeException(a);a.initCause(b);
        assertFalse(FalhaDeConexaoBanco.identificar(a));
    }
}
