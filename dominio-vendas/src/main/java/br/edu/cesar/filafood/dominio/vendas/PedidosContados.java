package br.edu.cesar.filafood.dominio.vendas;

import java.time.LocalDate;
import java.util.List;

/**
 * Porta de saída: pedidos no estado concluído da unidade, pela data de conclusão, com o desconto e os
 * itens (preço gravado). Pedido cancelado depois de concluído não entra. O adaptador lê o contexto
 * de atendimento; esta funcionalidade nunca altera pedido.
 */
public interface PedidosContados {

    List<PedidoContado> concluidosDaUnidade(String unidadeId, LocalDate inicio, LocalDate fim,
            Modalidade modalidade);
}
