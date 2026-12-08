package br.edu.cesar.filafood.dominio.cupom.pedido;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;

/**
 * Estados do pedido e o histórico de transições (RN 5).
 *
 * <p>A sequência normal é enviado, em preparo e concluído. A recusa ocorre na passagem para em
 * preparo, quando falta saldo (F1 RN 4). Não se pula etapa nem se altera pedido recusado ou
 * cancelado. Pedido concluído só assume o estado cancelado, e apenas pelo desfecho da entrega
 * (F2 RN 6). Toda transição grava data e hora.
 */
public class CicloDoPedido {

    private final List<TransicaoDoPedido> transicoes = new ArrayList<>();

    private CicloDoPedido(List<TransicaoDoPedido> historico) {
        transicoes.addAll(historico);
    }

    /** O pedido nasce enviado (RN 2), com a hora de recebimento pela unidade. */
    public static CicloDoPedido enviado(Instant em) {
        return new CicloDoPedido(List.of(new TransicaoDoPedido(EstadoDoPedido.ENVIADO, em, "")));
    }

    /** Reconstitui o histórico gravado, que começa sempre no envio. */
    public static CicloDoPedido reconstituir(List<TransicaoDoPedido> historico) {
        if (historico == null || historico.isEmpty() || historico.getFirst().estado() != EstadoDoPedido.ENVIADO) {
            throw new IllegalArgumentException("o histórico do pedido começa no envio");
        }
        return new CicloDoPedido(historico);
    }

    public synchronized EstadoDoPedido estado() {
        return transicoes.getLast().estado();
    }

    public synchronized List<TransicaoDoPedido> transicoes() {
        return List.copyOf(transicoes);
    }

    public synchronized void iniciarPreparo(Instant em) {
        transitar(EstadoDoPedido.EM_PREPARO, em, "", Origem.COZINHA);
    }

    public synchronized void recusar(String motivo, Instant em) {
        transitar(EstadoDoPedido.RECUSADO, em, motivo, Origem.COZINHA);
    }

    public synchronized void concluir(Instant em) {
        transitar(EstadoDoPedido.CONCLUIDO, em, "", Origem.COZINHA);
    }

    /** O cancelamento confere quem cancela e o motivo pela RN 6 antes de transitar. */
    public synchronized DesfechoDoCancelamento cancelar(Origem quem, String motivo, Instant em) {
        DesfechoDoCancelamento desfecho = CancelamentoDoPedido.avaliar(estado(), quem, motivo);
        transitar(EstadoDoPedido.CANCELADO, em, motivo, quem);
        return desfecho;
    }

    /** Confere a transição pela RN 5 sem gravá-la. */
    public static void exigirTransicao(EstadoDoPedido de, EstadoDoPedido para, Origem origem) {
        if (de.isFinal()) {
            throw new RegraDeNegocioException("pedido recusado ou cancelado não pode ser alterado");
        }
        if (de == EstadoDoPedido.CONCLUIDO) {
            if (para != EstadoDoPedido.CANCELADO || origem != Origem.ENTREGA) {
                throw new RegraDeNegocioException("pedido concluído só é cancelado pelo desfecho da entrega");
            }
            return;
        }
        if (para == EstadoDoPedido.CANCELADO) {
            return;
        }
        if (para == EstadoDoPedido.RECUSADO) {
            if (de != EstadoDoPedido.ENVIADO) {
                throw new RegraDeNegocioException("a recusa só ocorre ao iniciar o preparo");
            }
            return;
        }
        int distancia = ordem(para) - ordem(de);
        if (distancia <= 0) {
            throw new RegraDeNegocioException("o pedido não volta de etapa");
        }
        if (distancia > 1) {
            throw new RegraDeNegocioException("não é permitido pular etapa do pedido");
        }
    }

    private void transitar(EstadoDoPedido para, Instant em, String motivo, Origem origem) {
        exigirTransicao(estado(), para, origem);
        if (para == EstadoDoPedido.RECUSADO && (motivo == null || motivo.isBlank())) {
            throw new RegraDeNegocioException("informe o motivo da recusa");
        }
        if (em == null) {
            throw new IllegalArgumentException("a data e hora da transição são obrigatórias");
        }
        if (em.isBefore(transicoes.getLast().em())) {
            throw new RegraDeNegocioException("a transição não pode ser anterior à última registrada");
        }
        transicoes.add(new TransicaoDoPedido(para, em, motivo));
    }

    private static int ordem(EstadoDoPedido estado) {
        return switch (estado) {
            case ENVIADO -> 0;
            case EM_PREPARO -> 1;
            case CONCLUIDO -> 2;
            default -> throw new IllegalStateException("estado sem etapa: " + estado);
        };
    }
}
