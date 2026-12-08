package br.edu.cesar.filafood.dominio.preparo.atraso;

import java.time.Instant;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;

/**
 * Alerta de atraso gravado para o gestor (RN 6): quando o atraso do pedido passa de 15 minutos, uma
 * única vez por pedido, com a estação de maior carga da unidade no momento. O alerta não se edita.
 */
public record AlertaDeAtraso(UUID id, String pedidoId, String unidadeId, Instant registradoEm, long atrasoMinutos,
        EstacaoId estacaoDeMaiorCarga, String nomeDaEstacao, int cargaMinutos) {
}
