package br.edu.cesar.filafood.dominio.preparo.atraso;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.suporte.MundoDaCozinha;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos do atraso e do alerta ao gestor (F11 RN 6). */
public class AtrasoSteps {

    private final MundoDaCozinha mundo;
    private Instant consultadoEm;

    public AtrasoSteps(MundoDaCozinha mundo) {
        this.mundo = mundo;
    }

    @Quando("o gestor consulta os atrasos às {string}")
    public void consulta(String hora) {
        consultadoEm = MundoDaCozinha.as(hora);
    }

    @Quando("o sistema vigia os atrasos às {string}")
    public void vigia(String hora) {
        mundo.vigilancia.vigiar(mundo.pedidos.abertosDaUnidade(mundo.unidade), mundo.estacoes.daUnidade(mundo.unidade),
                MundoDaCozinha.as(hora));
    }

    @Então("os pedidos atrasados são:")
    public void atrasados(List<Map<String, String>> esperado) {
        List<PedidoNaCozinha> atrasados = mundo.pedidos.todos().stream().filter(p -> p.atrasadoEm(consultadoEm))
                .sorted((a, b) -> Long.compare(b.atrasoEm(consultadoEm), a.atrasoEm(consultadoEm))).toList();
        assertEquals(esperado.size(), atrasados.size(), "quantidade de atrasados");
        for (int i = 0; i < esperado.size(); i++) {
            assertEquals(esperado.get(i).get("pedido").strip(), atrasados.get(i).pedidoId());
            assertEquals(Long.parseLong(esperado.get(i).get("atraso").strip()), atrasados.get(i).atrasoEm(consultadoEm));
        }
    }

    @Então("são gravados os alertas:")
    public void alertasGravados(List<Map<String, String>> esperado) {
        List<AlertaDeAtraso> alertas = mundo.alertas.daUnidade(mundo.unidade);
        assertEquals(esperado.size(), alertas.size(), "quantidade de alertas");
        for (Map<String, String> linha : esperado) {
            AlertaDeAtraso alerta = alerta(linha.get("pedido").strip());
            assertEquals(Long.parseLong(linha.get("atraso").strip()), alerta.atrasoMinutos(), "atraso");
            assertEquals(linha.get("estação de maior carga").strip(), alerta.nomeDaEstacao(), "estação de maior carga");
            assertEquals(Integer.parseInt(linha.get("carga").strip()), alerta.cargaMinutos(), "carga");
        }
    }

    @Então("não há alerta para o {string}")
    public void semAlerta(String pedido) {
        assertFalse(mundo.alertas.existeParaPedido(pedido), "não esperava alerta para " + pedido);
    }

    @Então("há {int} alerta(s) para o {string}")
    public void quantidadeDeAlertas(int quantidade, String pedido) {
        assertEquals(quantidade, mundo.alertas.daUnidade(mundo.unidade).stream()
                .filter(alerta -> alerta.pedidoId().equals(pedido)).count());
    }

    @Então("o alerta do {string} aponta a {string}, mesmo sem item do pedido nela")
    public void apontaAEstacao(String pedido, String estacao) {
        assertEquals(estacao, alerta(pedido).nomeDaEstacao());
        assertFalse(mundo.pedido(pedido).temItemNaEstacao(mundo.estacao(estacao).id()),
                "o cenário pede um pedido sem item na estação de maior carga");
    }

    @Então("o {string} foi concluído {int} minutos depois do prazo prometido")
    public void concluidoDepoisDoPrazo(String pedido, int minutos) {
        assertTrue(mundo.pedido(pedido).diferencaNaConclusao().isPresent(), "esperava o pedido concluído");
        assertEquals(minutos, mundo.pedido(pedido).diferencaNaConclusao().get());
    }

    private AlertaDeAtraso alerta(String pedido) {
        return mundo.alertas.daUnidade(mundo.unidade).stream().filter(alerta -> alerta.pedidoId().equals(pedido))
                .findFirst().orElseThrow(() -> new AssertionError("esperava alerta para " + pedido));
    }
}
