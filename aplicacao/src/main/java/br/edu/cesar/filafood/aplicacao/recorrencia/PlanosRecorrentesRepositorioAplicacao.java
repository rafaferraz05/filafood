package br.edu.cesar.filafood.aplicacao.recorrencia;

import br.edu.cesar.filafood.dominio.recorrencia.PlanoRecorrente;
import java.util.List;
import java.util.Optional;

public interface PlanosRecorrentesRepositorioAplicacao {
    void inserir(PlanoRecorrente plano);
    Optional<PlanoRecorrente> buscarDoCliente(String id, String clienteId);
    /** Exige transação: bloqueia a raiz até commit/rollback antes de ler as ocorrências. */
    Optional<PlanoRecorrente> bloquearDoCliente(String id, String clienteId);
    List<PlanoRecorrente> listarDoCliente(String clienteId);
    /** Só aceita raiz previamente bloqueada na mesma transação. */
    void atualizar(PlanoRecorrente plano);
}
