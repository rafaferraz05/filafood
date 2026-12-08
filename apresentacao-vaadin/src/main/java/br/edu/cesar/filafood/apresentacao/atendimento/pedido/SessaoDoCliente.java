package br.edu.cesar.filafood.apresentacao.atendimento.pedido;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.vaadin.flow.server.VaadinSession;

import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;

/** O identificador do cliente é criado no servidor e permanece na sessão de demonstração. */
@Component
public class SessaoDoCliente {

    private static final String CLIENTE = SessaoDoCliente.class.getName() + ".cliente";
    private static final String RASCUNHO = SessaoDoCliente.class.getName() + ".rascunho";

    public UUID id() {
        VaadinSession sessao = VaadinSession.getCurrent();
        UUID cliente = (UUID) sessao.getAttribute(CLIENTE);
        if (cliente == null) {
            cliente = UUID.randomUUID();
            sessao.setAttribute(CLIENTE, cliente);
        }
        return cliente;
    }

    Pedido rascunho() {
        VaadinSession sessao = VaadinSession.getCurrent();
        Pedido pedido = (Pedido) sessao.getAttribute(RASCUNHO);
        if (pedido == null) {
            pedido = new Pedido(UUID.randomUUID().toString(), id().toString());
            sessao.setAttribute(RASCUNHO, pedido);
        }
        return pedido;
    }

    boolean atual(Pedido pedido) {
        return VaadinSession.getCurrent().getAttribute(RASCUNHO) == pedido;
    }

    void exigirAtual(Pedido pedido) {
        if (!atual(pedido)) {
            throw new RegraDeNegocioException("este rascunho foi enviado ou descartado em outra aba. Recarregue a página");
        }
    }

    void encerrar(Pedido pedido) {
        exigirAtual(pedido);
        VaadinSession.getCurrent().setAttribute(RASCUNHO, null);
    }
}
