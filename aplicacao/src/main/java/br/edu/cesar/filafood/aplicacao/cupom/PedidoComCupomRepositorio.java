package br.edu.cesar.filafood.aplicacao.cupom;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.pedido.Modalidade;
import br.edu.cesar.filafood.dominio.cupom.total.TotalDoPedido;
import br.edu.cesar.filafood.dominio.entrega.Coordenada;

/**
 * Porta do pedido que a F10 precisa no registro compartilhado: gravar a modalidade, os valores, o
 * cupom e o preço do momento no envio, consultar os pedidos da unidade com o histórico de estados e
 * cancelar com motivo. O pedido em si é criado pelo envio da F4.
 */
public interface PedidoComCupomRepositorio {

    /**
     * Grava o que a F10 acrescenta ao pedido recém-enviado.
     *
     * @param precoPorProduto preço unitário do momento, por id do produto
     * @param coordenada coordenada da região de entrega, usada pela F2; vazia na retirada
     */
    void registrarEnvio(String pedidoId, Modalidade modalidade, TotalDoPedido total, Optional<String> cupom,
            Map<String, BigDecimal> precoPorProduto, Optional<Coordenada> coordenada);

    /** Se o cliente tem pedido fora dos estados recusado e cancelado, sem contar este (RN 3). */
    boolean clienteTemPedidoAnterior(String clienteId, String exceto);

    /** Estado do pedido lido sob bloqueio de escrita até o fim do cancelamento. */
    Optional<EstadoDoPedido> estadoParaAlterar(String pedidoId);

    /** Cancela o pedido enviado, com o motivo na transição. */
    void marcarCancelado(String pedidoId, String motivo);

    /** Põe o motivo na transição de cancelamento que a devolução da F1 acabou de gravar. */
    void motivarCancelamento(String pedidoId, String motivo);

    List<PedidoDaUnidade> daUnidade(String unidadeId);

    Optional<DetalheDoPedido> detalhe(String pedidoId);
}
