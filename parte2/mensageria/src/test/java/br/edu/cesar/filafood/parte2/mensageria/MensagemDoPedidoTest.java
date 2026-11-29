package br.edu.cesar.filafood.parte2.mensageria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.edu.cesar.filafood.parte2.persistencia.ItemDoPedido;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class MensagemDoPedidoTest {

    @Test
    void idaEVoltaPreservaOPedido() throws Exception {
        var mensagem = new MensagemDoPedido("p-1", "Ana", "boaviagem",
                List.of(new ItemDoPedido("Pão", 1), new ItemDoPedido("Carne", 2)));

        assertEquals(mensagem, MensagemDoPedido.deBytes(mensagem.paraBytes()));
    }

    @Test
    void formatoDoJsonEOContratoComOConsumidor() {
        var mensagem = new MensagemDoPedido("p-1", "Ana", "centro", List.of(new ItemDoPedido("Pao", 1)));

        assertEquals("{\"id\":\"p-1\",\"cliente\":\"Ana\",\"regiao\":\"centro\","
                        + "\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":1}]}",
                new String(mensagem.paraBytes(), StandardCharsets.UTF_8));
    }

    @Test
    void itemInvalidoNaMensagemNaoViraPedido() {
        byte[] corpo = "{\"id\":\"p\",\"cliente\":\"A\",\"regiao\":\"centro\",\"itens\":[{\"insumo\":\"Pao\",\"quantidade\":0}]}"
                .getBytes(StandardCharsets.UTF_8);

        assertThrows(Exception.class, () -> MensagemDoPedido.deBytes(corpo));
    }

    @Test
    void filaDaRegiao() {
        assertEquals("pedidos.boaviagem", Topologia.filaDaRegiao("boaviagem"));
    }
}
