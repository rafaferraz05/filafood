package br.edu.cesar.filafood.dominio.cupom.pedido;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import br.edu.cesar.filafood.dominio.cupom.suporte.MundoDoCupom;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos dos estados do pedido e do histórico com data e hora (F10 RN 5). */
public class EstadosSteps {

    private final MundoDoCupom mundo;

    public EstadosSteps(MundoDoCupom mundo) {
        this.mundo = mundo;
    }

    @Dado("o pedido {string} enviado em {string} às {string}")
    public void enviado(String pedido, String dia, String hora) {
        mundo.pedidoId = pedido;
        mundo.ciclo = CicloDoPedido.enviado(mundo.em(LocalDate.parse(dia), hora));
    }

    @Dado("o pedido {string} em preparo desde {string} às {string}")
    public void emPreparo(String pedido, String dia, String hora) {
        mundo.pedidoId = pedido;
        mundo.ciclo = CicloDoPedido.enviado(mundo.em(LocalDate.parse(dia), hora).minusSeconds(600));
        mundo.ciclo.iniciarPreparo(mundo.as(hora));
    }

    @Dado("o pedido {string} concluído em {string} às {string}")
    public void concluido(String pedido, String dia, String hora) {
        mundo.pedidoId = pedido;
        mundo.ciclo = CicloDoPedido.enviado(mundo.em(LocalDate.parse(dia), hora).minusSeconds(1800));
        mundo.ciclo.iniciarPreparo(mundo.em(LocalDate.parse(dia), hora).minusSeconds(900));
        mundo.ciclo.concluir(mundo.as(hora));
    }

    @Dado("o pedido {string} {string} em {string} às {string}")
    public void finalizado(String pedido, String estado, String dia, String hora) {
        mundo.pedidoId = pedido;
        mundo.ciclo = CicloDoPedido.enviado(mundo.em(LocalDate.parse(dia), hora).minusSeconds(600));
        switch (estado) {
            case "recusado" -> mundo.ciclo.recusar("falta de saldo do insumo Alface", mundo.as(hora));
            case "cancelado" -> mundo.ciclo.cancelar(Origem.CLIENTE, "desisti do pedido", mundo.as(hora));
            default -> throw new IllegalArgumentException("estado inicial desconhecido no cenário: " + estado);
        }
    }

    @Quando("a cozinha inicia o preparo às {string}")
    public void iniciaPreparo(String hora) {
        mundo.tentar(() -> mundo.ciclo.iniciarPreparo(mundo.as(hora)));
    }

    @Quando("a cozinha conclui o pedido às {string}")
    public void conclui(String hora) {
        mundo.tentar(() -> mundo.ciclo.concluir(mundo.as(hora)));
    }

    @Quando("a cozinha recusa o pedido às {string} por {string}")
    public void recusa(String hora, String motivo) {
        mundo.tentar(() -> mundo.ciclo.recusar(motivo, mundo.as(hora)));
    }

    @Quando("o gestor cancela o pedido às {string} por {string}")
    public void gestorCancela(String hora, String motivo) {
        mundo.tentar(() -> mundo.desfecho = mundo.ciclo.cancelar(Origem.GESTOR, motivo, mundo.as(hora)));
    }

    @Quando("a entrega cancela o pedido às {string} por {string}")
    public void entregaCancela(String hora, String motivo) {
        mundo.tentar(() -> mundo.desfecho = mundo.ciclo.cancelar(Origem.ENTREGA, motivo, mundo.as(hora)));
    }

    @Então("o pedido fica {string}")
    public void pedidoFica(String estado) {
        assertEquals(estado, mundo.ciclo.estado().rotulo());
    }

    @Então("a transição é recusada com {string}")
    public void transicaoRecusada(String mensagem) {
        assertEquals(mensagem, mundo.mensagemDaRecusa());
    }

    @Então("o histórico do pedido é:")
    public void historico(List<Map<String, String>> esperado) {
        mundo.semRecusa();
        List<TransicaoDoPedido> transicoes = mundo.ciclo.transicoes();
        assertEquals(esperado.size(), transicoes.size(), "quantidade de transições");
        for (int i = 0; i < esperado.size(); i++) {
            assertEquals(esperado.get(i).get("estado").strip(), transicoes.get(i).estado().rotulo());
            assertEquals(esperado.get(i).get("hora").strip(), MundoDoCupom.horaLocal(transicoes.get(i).em()));
        }
    }

    @Então("o histórico do pedido termina em {string} às {string} com o motivo {string}")
    public void terminaEm(String estado, String hora, String motivo) {
        TransicaoDoPedido ultima = mundo.ciclo.transicoes().getLast();
        assertEquals(estado, ultima.estado().rotulo());
        assertEquals(hora, MundoDoCupom.horaLocal(ultima.em()));
        assertEquals(motivo, ultima.motivo());
    }
}
