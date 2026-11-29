package br.edu.cesar.filafood.parte2.central;

/** Entrada validada tanto pela API quanto pelo serviço; limites do schema SQL. */
public record CancelamentoDoPedido(String id, String motivo) {
    public CancelamentoDoPedido {
        if (id == null || id.isBlank() || id.length() > 40)
            throw new IllegalArgumentException("O id deve ter entre 1 e 40 caracteres.");
        if (motivo == null || motivo.isBlank() || motivo.strip().length() > 200)
            throw new IllegalArgumentException("O motivo deve ter entre 1 e 200 caracteres.");
        id = id.strip(); motivo = motivo.strip();
    }
}
