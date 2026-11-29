package br.edu.cesar.filafood.dominio.recorrencia;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Contrato de reconstituição; não é comando aceito de uma tela. */
public record EstadoPersistidoDoPlano(String id, String clienteId, String nome, String enderecoId,
        List<ItemDoPlano> itens, AgendaSemanal agenda, BigDecimal limiteProdutos,
        PlanoRecorrente.Estado estado, Instant confirmadoEm, Instant autorizadasDepoisDe,
        Instant ultimaAlteracao, List<Ocorrencia> ocorrencias) {
    public EstadoPersistidoDoPlano {
        itens = List.copyOf(itens);
        ocorrencias = List.copyOf(ocorrencias);
    }
}
