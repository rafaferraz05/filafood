package br.edu.cesar.filafood.parte2.restaurante;

import java.util.Objects;

/** Atraso de demonstracao antes da transacao, uma vez por entrega do broker. */
final class AtrasoPreparo {
    private final long milissegundos;
    private final EsperaPeloPedido.Pausa pausa;

    AtrasoPreparo(String valor) { this(valor, Thread::sleep); }

    AtrasoPreparo(String valor, EsperaPeloPedido.Pausa pausa) {
        try {
            milissegundos = Long.parseLong(valor == null || valor.isBlank() ? "0" : valor.trim());
        } catch (NumberFormatException erro) {
            throw new IllegalArgumentException("ATRASO_PREPARO_MS deve ser um inteiro entre 0 e 60000.", erro);
        }
        if (milissegundos < 0 || milissegundos > 60000)
            throw new IllegalArgumentException("ATRASO_PREPARO_MS deve estar entre 0 e 60000.");
        this.pausa = Objects.requireNonNull(pausa);
    }

    void aguardar(String id) throws InterruptedException {
        if (milissegundos == 0) return;
        System.out.printf("[restaurante] pedido=%s atrasoPreparoMs=%d inicio%n", id, milissegundos);
        pausa.aguardar(milissegundos);
        System.out.printf("[restaurante] pedido=%s atrasoPreparoMs=%d fim%n", id, milissegundos);
    }
}
