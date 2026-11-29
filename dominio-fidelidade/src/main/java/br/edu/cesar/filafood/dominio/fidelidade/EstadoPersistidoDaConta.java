package br.edu.cesar.filafood.dominio.fidelidade;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Fotografia para persistência; nunca aceitar este objeto diretamente do navegador. */
public record EstadoPersistidoDaConta(String clienteId, long saldo,
        Map<String, BigDecimal> entregasCreditadas, Map<String, Resgate> resgates,
        Map<String, String> historicoDeVinculos, List<MovimentacaoDePontos> extrato) {
    public EstadoPersistidoDaConta {
        entregasCreditadas = Map.copyOf(entregasCreditadas);
        resgates = Map.copyOf(resgates);
        historicoDeVinculos = Map.copyOf(historicoDeVinculos);
        extrato = List.copyOf(extrato);
    }
}
