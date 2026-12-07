package br.edu.cesar.filafood.aplicacao.atendimento.funcionario;

import java.util.Optional;
import java.util.UUID;

/** Identifica no servidor a unidade do gestor que está operando. */
public interface UnidadeDoGestor {
    Optional<UUID> atual();
}
