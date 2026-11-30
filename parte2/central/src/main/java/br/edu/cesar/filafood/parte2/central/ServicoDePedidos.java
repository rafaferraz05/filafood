package br.edu.cesar.filafood.parte2.central;

import br.edu.cesar.filafood.parte2.persistencia.Pedidos;
import br.edu.cesar.filafood.parte2.persistencia.Pedidos.Estado;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * Recebe o pedido validado: grava {@code ENVIADO} e publica na fila da região, na mesma
 * transação. O commit só acontece depois da confirmação do broker; se a publicação falhar,
 * o rollback tira o pedido do banco e o cliente recebe 503 para tentar de novo. Assim não
 * fica pedido ENVIADO sem mensagem na fila.
 *
 * <p>Como a publicação acontece antes do commit, o restaurante pode receber a mensagem antes
 * de o pedido ficar visível. Ele não encontra a linha ({@code PEDIDO_NAO_VISIVEL}), espera
 * 5 x 50 ms e tenta de novo; na prática o commit já aconteceu e o pedido é processado.
 *
 * <p>Janela restante: o broker confirma e o commit falha logo depois (banco cai nesse
 * instante). Sobra uma mensagem de um pedido que não está no banco; o restaurante não o
 * encontra, a mensagem passa pela fila de retry e, depois de 3 tentativas, termina na DLQ,
 * sem baixar estoque. O inverso (pedido no banco sem mensagem) não acontece. Fechar a janela
 * por completo exigiria um outbox transacional, que fica fora do escopo.
 */
public final class ServicoDePedidos {

    private static final String VIOLACAO_DE_CHAVE = "23505";

    public sealed interface Resultado {
        String id();
    }

    /** Pedido novo, gravado e publicado. */
    public record Aceito(String id, String fila) implements Resultado {}

    /** O id já existia: nada é gravado nem publicado de novo. */
    public record Duplicado(String id, Estado estado) implements Resultado {}

    public static final class RegiaoNaoAtendida extends Exception {
        public RegiaoNaoAtendida(String regiao) {
            super("Nenhuma unidade atende a região " + regiao + ".");
        }
    }

    public static final class FalhaAoEnfileirar extends Exception {
        public FalhaAoEnfileirar(Throwable causa) {
            super("Não foi possível enfileirar o pedido; tente novamente.", causa);
        }
    }

    private final DataSource banco;
    private final Roteador roteador;
    private final PublicadorDePedidos publicador;
    private final Pedidos pedidos = new Pedidos();

    public ServicoDePedidos(DataSource banco, Roteador roteador, PublicadorDePedidos publicador) {
        this.banco = banco;
        this.roteador = roteador;
        this.publicador = publicador;
    }

    public Resultado receber(PedidoRecebido pedido)
            throws RegiaoNaoAtendida, FalhaAoEnfileirar, SQLException {
        String fila = roteador.filaPara(pedido.regiao())
                .orElseThrow(() -> new RegiaoNaoAtendida(pedido.regiao()));

        try (Connection conexao = banco.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                pedidos.registrarEnviado(conexao, pedido.id(), pedido.regiao());
            } catch (SQLException e) {
                conexao.rollback();
                if (VIOLACAO_DE_CHAVE.equals(e.getSQLState())) {
                    return new Duplicado(pedido.id(), pedidos.estado(conexao, pedido.id()).orElseThrow());
                }
                throw e;
            }

            try {
                publicador.publicar(fila, pedido);
            } catch (IOException | RuntimeException e) {
                conexao.rollback();
                throw new FalhaAoEnfileirar(e);
            }
            conexao.commit();
            return new Aceito(pedido.id(), fila);
        }
    }

    public enum SituacaoDoCancelamento { CANCELADO, JA_CANCELADO, NAO_ENCONTRADO, CONFLITO }
    public record ResultadoDoCancelamento(String id, SituacaoDoCancelamento situacao, Estado estado) {}

    /**
     * O UPDATE condicional disputa a mesma linha que iniciarPreparo. Não publica outra
     * mensagem: a mensagem original continua na fila e o consumidor observa CANCELADO.
     * A resposta só é devolvida depois do commit. Repetições preservam o primeiro motivo.
     */
    public ResultadoDoCancelamento cancelar(String id, String motivo) throws SQLException {
        var comando = new CancelamentoDoPedido(id, motivo);
        try (Connection conexao = banco.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                boolean alterou = pedidos.cancelar(conexao, comando.id(), comando.motivo());
                ResultadoDoCancelamento resultado;
                if (alterou) {
                    resultado = new ResultadoDoCancelamento(comando.id(), SituacaoDoCancelamento.CANCELADO, Estado.CANCELADO);
                } else {
                    var atual = pedidos.estado(conexao, comando.id());
                    var situacao = atual.isEmpty() ? SituacaoDoCancelamento.NAO_ENCONTRADO
                            : atual.get() == Estado.CANCELADO ? SituacaoDoCancelamento.JA_CANCELADO
                            : SituacaoDoCancelamento.CONFLITO;
                    resultado = new ResultadoDoCancelamento(comando.id(), situacao, atual.orElse(null));
                }
                conexao.commit();
                return resultado;
            } catch (SQLException | RuntimeException erro) {
                try { conexao.rollback(); } catch (SQLException rollback) { erro.addSuppressed(rollback); }
                throw erro;
            }
        }
    }

    /** O estado que o cliente vê: lido do banco, atualizado quando o restaurante processa. */
    public Optional<Estado> consultar(String id) throws SQLException {
        try (Connection conexao = banco.getConnection()) {
            return pedidos.estado(conexao, id);
        }
    }

    public boolean brokerDisponivel() {
        return publicador.disponivel();
    }

    public boolean bancoDisponivel() {
        try (Connection conexao = banco.getConnection()) {
            return conexao.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }
}
