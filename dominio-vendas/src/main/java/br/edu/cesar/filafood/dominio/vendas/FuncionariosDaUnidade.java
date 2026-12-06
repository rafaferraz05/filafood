package br.edu.cesar.filafood.dominio.vendas;

import java.util.Optional;

/** Porta de saída: consulta o funcionário no contexto de atendimento (F5). */
public interface FuncionariosDaUnidade {

    Optional<FuncionarioDaUnidade> porId(String funcionarioId);
}
