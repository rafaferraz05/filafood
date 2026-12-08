package br.edu.cesar.filafood.dominio.preparo.fila;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import br.edu.cesar.filafood.dominio.preparo.suporte.MundoDaCozinha;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos da ordem da fila de preparo (F11 RN 4). */
public class FilaSteps {

    private final MundoDaCozinha mundo;
    private List<PedidoNaCozinha> fila = List.of();
    private Instant consultadaEm;

    public FilaSteps(MundoDaCozinha mundo) {
        this.mundo = mundo;
    }

    @Quando("a cozinha consulta a fila às {string}")
    public void consultaFila(String hora) {
        consultadaEm = MundoDaCozinha.as(hora);
        fila = OrdemDaFila.ordenar(mundo.pedidos.abertosDaUnidade(mundo.unidade), consultadaEm);
    }

    @Quando("a cozinha consulta a fila da {string} às {string}")
    public void consultaFilaDaEstacao(String estacao, String hora) {
        consultadaEm = MundoDaCozinha.as(hora);
        fila = OrdemDaFila.daEstacao(mundo.pedidos.abertosDaUnidade(mundo.unidade), mundo.estacao(estacao).id(),
                consultadaEm);
    }

    @Então("a fila de preparo é:")
    public void filaEh(List<Map<String, String>> esperado) {
        assertEquals(esperado.size(), fila.size(), "tamanho da fila");
        for (int i = 0; i < esperado.size(); i++) {
            Map<String, String> linha = esperado.get(i);
            PedidoNaCozinha pedido = fila.get(i);
            assertEquals(linha.get("pedido").strip(), pedido.pedidoId(), "posição " + (i + 1));
            assertEquals(Long.parseLong(linha.get("folga").strip()), pedido.folgaEm(consultadaEm), "folga");
            assertEquals("sim".equals(linha.get("atrasado").strip()), pedido.atrasadoEm(consultadaEm), "atrasado");
        }
    }

    @Então("a ordem da fila é {string}")
    public void ordemEh(String ordem) {
        assertEquals(ordem, fila.stream().map(PedidoNaCozinha::pedidoId).collect(Collectors.joining(", ")));
    }
}
