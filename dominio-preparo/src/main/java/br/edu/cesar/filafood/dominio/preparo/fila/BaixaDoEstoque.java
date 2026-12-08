package br.edu.cesar.filafood.dominio.preparo.fila;

import java.util.Optional;

/**
 * A baixa automática do estoque da F1 RN 4, acionada ao iniciar o preparo. Devolve o motivo da
 * recusa quando falta saldo; vazio quando a baixa foi gravada. A regra da baixa continua na F1.
 */
@FunctionalInterface
public interface BaixaDoEstoque {

    Optional<String> baixar();
}
