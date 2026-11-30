package br.edu.cesar.filafood.parte2.restaurante;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.cesar.filafood.parte2.restaurante.ConsumidorDePedidos.Resultado.*;

class AtrasoPreparoTest {
    @Test void padraoEZeroNaoDormem() throws Exception {
        for (String valor : new String[]{null,""," ","0"})
            new AtrasoPreparo(valor, ms -> fail("Pausa desnecessaria")).aguardar("p1");
    }
    @Test void valorConfiguradoELimiteSaoRepassados() throws Exception {
        var pausas = new ArrayList<Long>();
        new AtrasoPreparo(" 5000 ", pausas::add).aguardar("p1");
        new AtrasoPreparo("60000", pausas::add).aguardar("p1");
        assertEquals(List.of(5000L,60000L),pausas);
    }
    @Test void rejeitaConfiguracaoInvalida() {
        for (String valor : new String[]{"-1","60001","abc","1.5","99999999999999999999999"})
            assertThrows(IllegalArgumentException.class, () -> new AtrasoPreparo(valor),valor);
    }
    @Test void aguardaAntesDeProcessarEAck() throws Exception {
        var f = new RestauranteRetryLocalTest();
        var espera = new EsperaPeloPedido(m -> {f.eventos.add("processar");return CONCLUIDO;},ms -> fail());
        Restaurante.receber(f.canal,espera,"pedidos.centro",f.entrega(),new FalhaSimulada(0),
            new AtrasoPreparo("5000",ms -> {assertEquals(5000,ms);f.eventos.add("atraso");}));
        assertEquals(List.of("atraso","processar","ack"),f.eventos);
        assertNull(f.publicadas);
    }
    @Test void atrasoNaoSeRepeteNasTentativasLocais() throws Exception {
        var f = new RestauranteRetryLocalTest();
        var espera = new EsperaPeloPedido(m -> {f.eventos.add("processar");return PEDIDO_NAO_VISIVEL;},ms -> f.eventos.add("retry-local"));
        Restaurante.receber(f.canal,espera,"pedidos.centro",f.entrega(),new FalhaSimulada(0),new AtrasoPreparo("5000",ms -> f.eventos.add("atraso")));
        assertEquals(1,Collections.frequency(f.eventos,"atraso"));
        assertEquals(6,Collections.frequency(f.eventos,"processar"));
        assertEquals(5,Collections.frequency(f.eventos,"retry-local"));
    }
    @Test void interrupcaoAntesDeProcessarDevolveMensagem() throws Exception {
        var f = new RestauranteRetryLocalTest();var entrega=f.entrega();
        var espera = new EsperaPeloPedido(m -> {fail("Nao pode abrir transacao");return CONCLUIDO;},ms -> fail());
        try {
            Restaurante.receber(f.canal,espera,"pedidos.centro",entrega,new FalhaSimulada(0),new AtrasoPreparo("5000",ms -> {throw new InterruptedException();}));
            assertTrue(Thread.currentThread().isInterrupted());
            assertEquals(List.of("nack-requeue"),f.eventos);assertNull(f.publicadas);
            assertEquals(1,entrega.getProperties().getHeaders().get("tentativa"));
        } finally {Thread.interrupted();}
    }
}
