package br.edu.cesar.filafood.parte2.restaurante;

import static org.junit.jupiter.api.Assertions.*;
import static br.edu.cesar.filafood.parte2.restaurante.ConsumidorDePedidos.Resultado.*;
import br.edu.cesar.filafood.parte2.persistencia.Pedidos;
import com.zaxxer.hikari.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;

/** Reproduz a mensagem chegando antes do commit, sem depender de uma corrida aleatória. */
class VisibilidadePedidoPostgresTest {
    static HikariDataSource banco;
    static String url, usuario, senha, schema;
    @BeforeAll static void preparar() throws Exception {
        url=System.getenv("P2_TEST_JDBC_URL");
        Assumptions.assumeTrue(url!=null&&!url.isBlank(),"Defina P2_TEST_JDBC_URL para validar a visibilidade no PostgreSQL real.");
        usuario=System.getenv().getOrDefault("P2_TEST_DB_USER","postgres");
        senha=System.getenv().getOrDefault("P2_TEST_DB_PASSWORD","");
        schema="teste_visibilidade_"+UUID.randomUUID().toString().replace("-","");
        try(var c=DriverManager.getConnection(url,usuario,senha);var s=c.createStatement()) {
            s.execute("CREATE SCHEMA "+schema);s.execute("SET search_path TO "+schema);
            for(String nome:List.of("001_schema.sql","003_mensagem_processada.sql")) {
                String sql=Files.readString(Path.of("..","db",nome)).lines()
                        .filter(l->!l.stripLeading().startsWith("--"))
                        .collect(java.util.stream.Collectors.joining("\n"));
                for(String comando:sql.split(";"))if(!comando.isBlank())s.execute(comando);
            }
        }
        var config=new HikariConfig();config.setJdbcUrl(url);config.setUsername(usuario);config.setPassword(senha);
        config.setSchema(schema);config.setMaximumPoolSize(3);config.setConnectionTimeout(5000);
        config.setConnectionInitSql("SET statement_timeout = '5s'");banco=new HikariDataSource(config);
    }
    @AfterAll static void limpar() throws Exception {
        if(banco!=null)banco.close();
        if(schema!=null&&schema.matches("teste_visibilidade_[a-f0-9]{32}"))
            try(var c=DriverManager.getConnection(url,usuario,senha);var s=c.createStatement()) {s.execute("DROP SCHEMA "+schema+" CASCADE");}
    }
    @BeforeEach void reiniciarDados() throws Exception {
        try(var c=banco.getConnection();var s=c.createStatement()) {
            s.execute("DELETE FROM mensagem_processada");s.execute("DELETE FROM pedidos");
            s.execute("DELETE FROM estoque");s.execute("INSERT INTO estoque VALUES ('Pao',10)");
        }
    }
    static int numero(String sql) throws SQLException {
        try(var c=banco.getConnection();var s=c.createStatement();var rs=s.executeQuery(sql)){rs.next();return rs.getInt(1);}
    }
    static void confirmar(Connection c,boolean commit) {
        try {if(commit)c.commit();else c.rollback();}catch(SQLException e){throw new AssertionError(e);}
    }
    @Test void commitNoIntervaloTornaPedidoVisivelEmOutraTransacao() throws Exception {
        try(var central=banco.getConnection()) {
            central.setAutoCommit(false);new Pedidos().registrarEnviado(central,"p1","centro");
            var pausas=new AtomicInteger();var consultas=new AtomicInteger();var consumidor=new ConsumidorDePedidos(banco);
            var espera=new EsperaPeloPedido(m->{consultas.incrementAndGet();return consumidor.processar(m);},ms->{
                pausas.incrementAndGet();assertEquals(50,ms);
                // A única conexão ainda em uso é a da central: o consumidor liberou a sua antes da pausa.
                assertEquals(1,banco.getHikariPoolMXBean().getActiveConnections());
                confirmar(central,true);
            });
            assertEquals(CONCLUIDO,espera.processar(EsperaPeloPedidoTest.MENSAGEM));
            assertEquals(2,consultas.get());assertEquals(1,pausas.get());
            assertEquals(9,numero("SELECT saldo FROM estoque WHERE insumo='Pao'"));
            assertEquals(1,numero("SELECT count(*) FROM mensagem_processada WHERE pedido_id='p1'"));
        }
    }
    @Test void rollbackDaCentralMantemPedidoInvisivelSemBaixarEstoque() throws Exception {
        try(var central=banco.getConnection()) {
            central.setAutoCommit(false);new Pedidos().registrarEnviado(central,"p1","centro");
            var consultas=new AtomicInteger();var pausas=new AtomicInteger();var consumidor=new ConsumidorDePedidos(banco);
            var espera=new EsperaPeloPedido(m->{consultas.incrementAndGet();return consumidor.processar(m);},ms->{
                if(pausas.incrementAndGet()==1)confirmar(central,false);
            });
            assertEquals(PEDIDO_NAO_VISIVEL,espera.processar(EsperaPeloPedidoTest.MENSAGEM));
            assertEquals(6,consultas.get());assertEquals(5,pausas.get());
            assertEquals(10,numero("SELECT saldo FROM estoque WHERE insumo='Pao'"));
            assertEquals(0,numero("SELECT count(*) FROM mensagem_processada"));
        }
    }
    @Test void cancelamentoVisivelDepoisDaEsperaNaoBaixaEstoque() throws Exception {
        try(var central=banco.getConnection()) {
            central.setAutoCommit(false);var pedidos=new Pedidos();pedidos.registrarEnviado(central,"p1","centro");
            assertTrue(pedidos.cancelar(central,"p1","Desistencia"));
            var consumidor=new ConsumidorDePedidos(banco);
            var espera=new EsperaPeloPedido(consumidor::processar,ms->confirmar(central,true));
            assertEquals(JA_ENCERRADO,espera.processar(EsperaPeloPedidoTest.MENSAGEM));
            assertEquals(10,numero("SELECT saldo FROM estoque WHERE insumo='Pao'"));
            assertEquals(1,numero("SELECT count(*) FROM mensagem_processada WHERE pedido_id='p1'"));
        }
    }
}
