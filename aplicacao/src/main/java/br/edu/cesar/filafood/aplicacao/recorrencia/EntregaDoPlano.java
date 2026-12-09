package br.edu.cesar.filafood.aplicacao.recorrencia;

import br.edu.cesar.filafood.dominio.recorrencia.RegraDeRecorrenciaException;

/** Fotografia dos dados de entrega confirmados pelo cliente; não depende de endereço fictício. */
public record EntregaDoPlano(String nomeCliente, String endereco, String regiao) {
    public EntregaDoPlano {
        nomeCliente = validar(nomeCliente, 200, "nome do cliente");
        endereco = validar(endereco, 255, "endereço");
        regiao = validar(regiao, 100, "região");
    }
    private static String validar(String valor, int limite, String campo) {
        if (valor == null || valor.isBlank() || valor.strip().length() > limite)
            throw new RegraDeRecorrenciaException("informe " + campo + " com até " + limite + " caracteres");
        return valor.strip();
    }
}
