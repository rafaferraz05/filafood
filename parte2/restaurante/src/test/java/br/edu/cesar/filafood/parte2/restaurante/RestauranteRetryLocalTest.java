package br.edu.cesar.filafood.parte2.restaurante;

import static org.junit.jupiter.api.Assertions.*;
import static br.edu.cesar.filafood.parte2.restaurante.ConsumidorDePedidos.Resultado.*;
import com.rabbitmq.client.*;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Executa o callback real com um canal de teste; não substitui a demo com RabbitMQ. */
class RestauranteRetryLocalTest {
    final List<String> eventos=new ArrayList<>();
    AMQP.BasicProperties publicadas;
    String destino;
    final Channel canal=(Channel) Proxy.newProxyInstance(Channel.class.getClassLoader(),new Class<?>[]{Channel.class},(obj,metodo,args)->{
        switch(metodo.getName()) {
            case "getConnection": return conexao();
            case "basicPublish": destino=(String)args[1];publicadas=(AMQP.BasicProperties)args[3];eventos.add("publicar");return null;
            case "basicAck": assertEquals(7L,args[0]);assertEquals(false,args[1]);eventos.add("ack");return null;
            case "basicNack": assertEquals(7L,args[0]);assertEquals(false,args[1]);assertEquals(true,args[2]);eventos.add("nack-requeue");return null;
            case "waitForConfirmsOrDie": eventos.add("confirm");return null;
            case "confirmSelect", "addReturnListener", "close": return null;
            default: throw new AssertionError("Chamada inesperada: "+metodo.getName());
        }
    });
    Connection conexao() {
        return (Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(o,m,a)->{
            if(m.getName().equals("createChannel"))return canal;throw new AssertionError(m.getName());
        });
    }
    Delivery entrega() {
        var props=new AMQP.BasicProperties.Builder().messageId("p1").headers(Map.of("tentativa",1)).deliveryMode(2).build();
        return new Delivery(new Envelope(7,false,"","pedidos.centro"),props,EsperaPeloPedidoTest.MENSAGEM.paraBytes());
    }
    @Test void sucessoLocalEnviaAckSemRepublicar() throws Exception {
        var chamadas=new AtomicInteger();
        var espera=new EsperaPeloPedido(m->{eventos.add("processar");return chamadas.incrementAndGet()==1?PEDIDO_NAO_VISIVEL:CONCLUIDO;},ms->eventos.add("pausa"));
        Restaurante.receber(canal,espera,"pedidos.centro",entrega(),new FalhaSimulada(0));
        assertEquals(List.of("processar","pausa","processar","ack"),eventos);assertNull(publicadas);
    }
    @Test void encaminhaUmaVezSomenteAposEsgotarEsperaLocal() throws Exception {
        var espera=new EsperaPeloPedido(m->{eventos.add("processar");return PEDIDO_NAO_VISIVEL;},ms->eventos.add("pausa"));
        var original=entrega();Restaurante.receber(canal,espera,"pedidos.centro",original,new FalhaSimulada(0));
        assertEquals(6,Collections.frequency(eventos,"processar"));assertEquals(5,Collections.frequency(eventos,"pausa"));
        assertEquals(List.of("publicar","confirm","ack"),eventos.subList(11,eventos.size()));
        assertEquals("pedidos.centro.retry",destino);assertEquals(2,publicadas.getHeaders().get("tentativa"));
        assertEquals(1,original.getProperties().getHeaders().get("tentativa"));
    }
    @Test void interrupcaoFazRequeueSemPublicarNemAck() throws Exception {
        var espera=new EsperaPeloPedido(m->PEDIDO_NAO_VISIVEL,ms->{throw new InterruptedException();});
        try {
            Restaurante.receber(canal,espera,"pedidos.centro",entrega(),new FalhaSimulada(0));
            assertTrue(Thread.currentThread().isInterrupted());assertEquals(List.of("nack-requeue"),eventos);assertNull(publicadas);
        } finally {Thread.interrupted();}
    }
}
