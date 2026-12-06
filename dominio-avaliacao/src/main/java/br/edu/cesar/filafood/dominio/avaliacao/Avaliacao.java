package br.edu.cesar.filafood.dominio.avaliacao;

import java.time.Instant;
import java.util.List;

/**
 * Avaliação de um pedido concluído (raiz do agregado).
 *
 * A unidade e os produtos avaliados vêm do pedido, nunca do cliente (RN 5).
 */
public class Avaliacao {

    private final AvaliacaoId id;
    private final String pedidoId;
    private final String clienteId;
    private final String unidadeId;
    private final List<String> produtos;
    private final Nota nota;
    private final String comentario;
    private final Instant registradaEm;

    private Avaliacao(AvaliacaoId id, String pedidoId, String clienteId, String unidadeId, List<String> produtos,
            Nota nota, String comentario, Instant registradaEm) {
        this.id = id;
        this.pedidoId = pedidoId;
        this.clienteId = clienteId;
        this.unidadeId = unidadeId;
        this.produtos = List.copyOf(produtos);
        this.nota = nota;
        this.comentario = comentario;
        this.registradaEm = registradaEm;
    }

    /** F12 RN 1, RN 2, RN 4 e RN 5: valida e cria a avaliação a partir do pedido. */
    public static Avaliacao registrar(AvaliacaoId id, PedidoAvaliavel pedido, String clienteQueAvalia,
            String nota, String comentario, Instant agora) {
        if (id == null || pedido == null || agora == null) {
            throw new IllegalArgumentException("id, pedido e instante são obrigatórios");
        }
        if (!pedido.concluido()) {
            throw new RegraDeNegocioException("só pedidos concluídos podem ser avaliados");
        }
        if (clienteQueAvalia == null || !clienteQueAvalia.equals(pedido.clienteId())) {
            throw new RegraDeNegocioException("só o cliente do pedido pode avaliá-lo");
        }
        var notaValida = Nota.de(nota);
        var comentarioValido = Comentario.validar(comentario);
        return new Avaliacao(id, pedido.id(), pedido.clienteId(), pedido.unidadeId(), pedido.produtos(),
                notaValida, comentarioValido, agora);
    }

    /** Reconstitui a partir da persistência, sem repetir as validações do registro. */
    public static Avaliacao reconstituir(AvaliacaoId id, String pedidoId, String clienteId, String unidadeId,
            List<String> produtos, int nota, String comentario, Instant registradaEm) {
        return new Avaliacao(id, pedidoId, clienteId, unidadeId, produtos, new Nota(nota), comentario,
                registradaEm);
    }

    public AvaliacaoId getId() {
        return id;
    }

    public String getPedidoId() {
        return pedidoId;
    }

    public String getClienteId() {
        return clienteId;
    }

    public String getUnidadeId() {
        return unidadeId;
    }

    public List<String> getProdutos() {
        return produtos;
    }

    public Nota getNota() {
        return nota;
    }

    /** Comentário, ou {@code null} quando o cliente não escreveu nenhum. */
    public String getComentario() {
        return comentario;
    }

    public Instant getRegistradaEm() {
        return registradaEm;
    }
}
