package br.edu.cesar.filafood.parte2.restaurante;

import java.sql.*;
import java.util.*;

/** Identifica indisponibilidade JDBC sem transformar todo erro SQL em requeue infinito. */
final class FalhaDeConexaoBanco {
    private FalhaDeConexaoBanco() {}

    static boolean identificar(Throwable erro) {
        Set<Throwable> visitados = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Throwable> pendentes = new ArrayDeque<>();
        pendentes.add(erro);
        while (!pendentes.isEmpty()) {
            Throwable atual = pendentes.removeFirst();
            if (!visitados.add(atual)) continue;
            if (atual instanceof SQLException sql) {
                String estado = sql.getSQLState();
                if (sql instanceof SQLTransientConnectionException
                        || sql instanceof SQLNonTransientConnectionException
                        || sql instanceof SQLRecoverableException
                        || (estado != null && (estado.startsWith("08")
                            || Set.of("57P01", "57P02", "57P03").contains(estado)))) return true;
                if (sql.getNextException() != null) pendentes.add(sql.getNextException());
            }
            if (atual.getCause() != null) pendentes.add(atual.getCause());
        }
        return false;
    }
}
