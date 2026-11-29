package br.edu.cesar.filafood.dominio.recorrencia;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/** Fotografia imutável. AUTORIZADA é uma intenção local, não um pedido já criado na F4. */
public record Ocorrencia(Chave chave, Estado estado, Instant registradaEm,
        Map<String, BigDecimal> precosUnitarios, BigDecimal totalProdutos,
        String motivo, String pedidoId) {
    public enum Estado { PULADA, NAO_GERADA, AUTORIZADA, PEDIDO_REGISTRADO }
    public record Chave(String planoId, LocalDate data) {
        public Chave {
            planoId = Validacao.texto(planoId, "informe o plano da ocorrência");
            Objects.requireNonNull(data);
        }
    }
    public Ocorrencia {
        Objects.requireNonNull(chave); Objects.requireNonNull(estado); Objects.requireNonNull(registradaEm);
        precosUnitarios = Map.copyOf(precosUnitarios);
        totalProdutos = Validacao.dinheiro(totalProdutos, false, "total de produtos inválido");
        if (estado == Estado.NAO_GERADA) motivo = Validacao.texto(motivo, "informe o motivo da não geração");
        else Validacao.exigir(motivo == null, "somente ocorrência não gerada possui motivo");
        if (estado == Estado.PEDIDO_REGISTRADO) pedidoId = Validacao.texto(pedidoId, "informe o pedido gerado");
        else Validacao.exigir(pedidoId == null, "ocorrência sem pedido registrado não pode guardar pedido");
    }
    Ocorrencia comPedido(String id) {
        return new Ocorrencia(chave, Estado.PEDIDO_REGISTRADO, registradaEm,
                precosUnitarios, totalProdutos, null, id);
    }
}
