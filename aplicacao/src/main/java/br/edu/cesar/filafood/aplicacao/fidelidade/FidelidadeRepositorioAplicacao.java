package br.edu.cesar.filafood.aplicacao.fidelidade;

import br.edu.cesar.filafood.dominio.fidelidade.*;
import java.util.List;
import java.util.Optional;

public interface FidelidadeRepositorioAplicacao {
    Optional<ContaDeFidelidade> consultarConta(String clienteId);
    /** Criação idempotente e bloqueio da conta na mesma transação. */
    ContaDeFidelidade bloquearOuCriarConta(String clienteId);
    void atualizarConta(ContaDeFidelidade conta);
    void inserirRecompensa(Recompensa recompensa);
    Optional<Recompensa> bloquearRecompensa(String recompensaId);
    void atualizarRecompensa(Recompensa recompensa);
    List<Recompensa> listarRecompensasAtivas();
    List<Recompensa> listarRecompensasNaoExcluidas();
}
