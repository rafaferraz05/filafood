package br.edu.cesar.filafood.parte2.central;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class CancelamentoDoPedidoTest {
    @Test void normalizaEspacos() {
        var c = new CancelamentoDoPedido(" p1 ", " Desisti ");
        assertEquals("p1", c.id()); assertEquals("Desisti", c.motivo());
    }
    @Test void rejeitaIdsInvalidos() {
        for (String id : new String[] {null, "", "  ", "x".repeat(41)})
            assertThrows(IllegalArgumentException.class, () -> new CancelamentoDoPedido(id, "Desisti"));
    }
    @Test void rejeitaMotivosInvalidos() {
        for (String motivo : new String[] {null, "", "  ", "x".repeat(201)})
            assertThrows(IllegalArgumentException.class, () -> new CancelamentoDoPedido("p1", motivo));
    }
    @Test void aceitaLimitesDoBanco() {
        assertEquals(200, new CancelamentoDoPedido("p".repeat(40), "m".repeat(200)).motivo().length());
    }
}
