package br.edu.cesar.filafood.parte2.restaurante;

import static org.junit.jupiter.api.Assertions.*;
import static br.edu.cesar.filafood.parte2.restaurante.ConsumidorDePedidos.Resultado.*;
import br.edu.cesar.filafood.parte2.mensageria.MensagemDoPedido;
import br.edu.cesar.filafood.parte2.persistencia.ItemDoPedido;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class EsperaPeloPedidoTest {
    static final MensagemDoPedido MENSAGEM = new MensagemDoPedido("p1", "Ana", "centro", List.of(new ItemDoPedido("Pao",1)));
    @Test void resultadoVisivelNaoEsperaNemRepete() throws Exception {
        for(var resultado:List.of(CONCLUIDO, RECUSADO, DUPLICADO, JA_ENCERRADO)) {
            var chamadas=new AtomicInteger();
            var espera=new EsperaPeloPedido(m -> {chamadas.incrementAndGet();return resultado;}, ms -> fail("Não deveria esperar"));
            assertEquals(resultado,espera.processar(MENSAGEM));assertEquals(1,chamadas.get());
        }
    }
    @Test void paraAssimQuePedidoFicaVisivel() throws Exception {
        var chamadas=new AtomicInteger();var pausas=new ArrayList<Long>();
        var espera=new EsperaPeloPedido(m -> chamadas.incrementAndGet()<3?PEDIDO_NAO_VISIVEL:CONCLUIDO, pausas::add);
        assertEquals(CONCLUIDO,espera.processar(MENSAGEM));assertEquals(3,chamadas.get());assertEquals(List.of(50L,50L),pausas);
    }
    @Test void aceitaVisibilidadeNaUltimaTentativaPermitida() throws Exception {
        var chamadas=new AtomicInteger();var pausas=new ArrayList<Long>();
        var espera=new EsperaPeloPedido(m -> chamadas.incrementAndGet()<6?PEDIDO_NAO_VISIVEL:CONCLUIDO, pausas::add);
        assertEquals(CONCLUIDO,espera.processar(MENSAGEM));assertEquals(6,chamadas.get());assertEquals(Collections.nCopies(5,50L),pausas);
    }
    @Test void esgotamentoFazSeisConsultasECincoPausas() throws Exception {
        var chamadas=new AtomicInteger();var pausas=new ArrayList<Long>();
        var espera=new EsperaPeloPedido(m -> {chamadas.incrementAndGet();return PEDIDO_NAO_VISIVEL;}, pausas::add);
        assertEquals(PEDIDO_NAO_VISIVEL,espera.processar(MENSAGEM));assertEquals(6,chamadas.get());assertEquals(Collections.nCopies(5,50L),pausas);
    }
    @Test void erroSqlImediatoNaoViraEsperaPorVisibilidade() {
        var erro=new SQLException("sem conexão","08006");
        var espera=new EsperaPeloPedido(m -> {throw erro;}, ms -> fail("Não deveria esperar"));
        assertSame(erro,assertThrows(SQLException.class,()->espera.processar(MENSAGEM)));
    }
    @Test void erroSqlNaNovaConsultaInterrompeAsRepeticoes() {
        var chamadas=new AtomicInteger();var pausas=new ArrayList<Long>();var erro=new SQLException("falha");
        var espera=new EsperaPeloPedido(m -> {if(chamadas.incrementAndGet()==1)return PEDIDO_NAO_VISIVEL;throw erro;}, pausas::add);
        assertSame(erro,assertThrows(SQLException.class,()->espera.processar(MENSAGEM)));assertEquals(2,chamadas.get());assertEquals(List.of(50L),pausas);
    }
    @Test void interrupcaoNaoExecutaOutraConsulta() {
        var chamadas=new AtomicInteger();
        var espera=new EsperaPeloPedido(m -> {chamadas.incrementAndGet();return PEDIDO_NAO_VISIVEL;}, ms -> {throw new InterruptedException();});
        assertThrows(InterruptedException.class,()->espera.processar(MENSAGEM));assertEquals(1,chamadas.get());
    }
    @Test void umaMensagemNaoGastaTentativasDaProxima() throws Exception {
        var chamadas=new AtomicInteger();var pausas=new ArrayList<Long>();
        var espera=new EsperaPeloPedido(m -> {chamadas.incrementAndGet();return PEDIDO_NAO_VISIVEL;}, pausas::add);
        espera.processar(MENSAGEM);espera.processar(MENSAGEM);
        assertEquals(12,chamadas.get());assertEquals(Collections.nCopies(10,50L),pausas);
    }
}
