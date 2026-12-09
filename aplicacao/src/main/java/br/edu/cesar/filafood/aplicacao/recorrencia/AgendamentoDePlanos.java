package br.edu.cesar.filafood.aplicacao.recorrencia;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AgendamentoDePlanos {
    record Referencia(String id, String clienteId) {}
    record Situacao(EntregaDoPlano entrega, String ultimoErro, Instant tentativaEm, String resgateId) {}
    void definirResgate(String planoId, String resgateId);
    void configurar(String planoId, EntregaDoPlano entrega);
    Optional<Situacao> consultar(String planoId);
    /** Cursor limita o consumo de memória; cada plano é processado em sua própria transação. */
    List<Referencia> candidatosDepoisDe(String id, int limite);
    void registrarTentativa(String planoId, Instant quando, String erro);
}
