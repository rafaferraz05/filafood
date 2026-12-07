package br.edu.cesar.filafood.apresentacao.atendimento.funcionario;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.vaadin.flow.server.VaadinSession;

import br.edu.cesar.filafood.aplicacao.atendimento.funcionario.UnidadeDoGestor;

/** Guarda a unidade do perfil de demonstração na sessão Vaadin, compartilhada pelas abas. */
@Component
class SessaoDoGestor implements UnidadeDoGestor {

    private static final String CHAVE = SessaoDoGestor.class.getName();

    @Override
    public Optional<UUID> atual() {
        return Optional.ofNullable(VaadinSession.getCurrent())
                .map(sessao -> (UUID) sessao.getAttribute(CHAVE));
    }

    void selecionar(UUID unidadeId) {
        VaadinSession.getCurrent().setAttribute(CHAVE, unidadeId);
    }
}
