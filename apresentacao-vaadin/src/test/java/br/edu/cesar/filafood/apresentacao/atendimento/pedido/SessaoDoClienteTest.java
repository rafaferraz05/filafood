package br.edu.cesar.filafood.apresentacao.atendimento.pedido;
import com.vaadin.flow.server.VaadinSession;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SessaoDoClienteTest {
    @Test void fidelidadeEPedidoCompartilhamIdentidadeMasOutraSessaoNao() {
        try {
            var primeira = new VaadinSession(null) { @Override public boolean hasLock() { return true; } };
            VaadinSession.setCurrent(primeira);
            var cliente = new SessaoDoCliente();
            var id = cliente.id();
            assertEquals(id.toString(), cliente.rascunho().clienteId());
            assertEquals(id, new SessaoDoCliente().id());
            var segunda = new VaadinSession(null) { @Override public boolean hasLock() { return true; } };
            VaadinSession.setCurrent(segunda);
            assertNotEquals(id, cliente.id());
            java.lang.ref.Reference.reachabilityFence(primeira);
            java.lang.ref.Reference.reachabilityFence(segunda);
        } finally { VaadinSession.setCurrent(null); }
    }
}
