package br.edu.cesar.filafood.parte2.persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Estado do pedido no Postgres, com cada transição feita por um UPDATE condicional ao estado
 * de origem: {@code UPDATE pedidos SET estado = destino WHERE id = ? AND estado = origem}.
 *
 * <p>A corrida entre cancelar e iniciar o preparo se resolve no banco: os dois partem de
 * {@code ENVIADO}, o lock da linha os serializa e o segundo reavalia o {@code WHERE} sobre o
 * estado já gravado pelo primeiro, atualiza zero linhas e recebe {@code false}. Não há
 * SELECT-depois-UPDATE, então não existe a janela em que os dois leem {@code ENVIADO}.
 *
 * <p>Como em {@link BaixaDeEstoque}, nenhum método faz commit: o consumidor do restaurante
 * inicia o preparo e baixa o estoque na mesma transação ("em preparo" significa que a unidade
 * já consumiu os insumos). Ordem sugerida: {@link #iniciarPreparo} primeiro (trava o pedido e
 * barra o cancelamento), depois {@link BaixaDeEstoque#baixar}; se a baixa falhar, rollback e
 * {@link #recusar} numa nova transação.
 */
public final class Pedidos {

    public enum Estado { ENVIADO, EM_PREPARO, CONCLUIDO, RECUSADO, CANCELADO }

    /** Usado pela central ao aceitar o pedido. */
    public void registrarEnviado(Connection conexao, String id, String regiao) throws SQLException {
        try (PreparedStatement insert = conexao.prepareStatement(
                "INSERT INTO pedidos (id, regiao, estado) VALUES (?, ?, 'ENVIADO')")) {
            insert.setString(1, id);
            insert.setString(2, regiao);
            insert.executeUpdate();
        }
    }

    /** ENVIADO → EM_PREPARO. {@code false} se o pedido já saiu de ENVIADO (ex.: foi cancelado). */
    public boolean iniciarPreparo(Connection conexao, String id) throws SQLException {
        return transitar(conexao, id, Estado.ENVIADO, Estado.EM_PREPARO, null);
    }

    /** ENVIADO → CANCELADO. É o único estado em que o pedido pode ser cancelado. */
    public boolean cancelar(Connection conexao, String id, String motivo) throws SQLException {
        return transitar(conexao, id, Estado.ENVIADO, Estado.CANCELADO, exigirMotivo(motivo));
    }

    /** ENVIADO → RECUSADO, por exemplo quando falta saldo de insumo. */
    public boolean recusar(Connection conexao, String id, String motivo) throws SQLException {
        return transitar(conexao, id, Estado.ENVIADO, Estado.RECUSADO, exigirMotivo(motivo));
    }

    /** EM_PREPARO → CONCLUIDO. */
    public boolean concluir(Connection conexao, String id) throws SQLException {
        return transitar(conexao, id, Estado.EM_PREPARO, Estado.CONCLUIDO, null);
    }

    public Optional<Estado> estado(Connection conexao, String id) throws SQLException {
        try (PreparedStatement select = conexao.prepareStatement(
                "SELECT estado FROM pedidos WHERE id = ?")) {
            select.setString(1, id);
            try (ResultSet rs = select.executeQuery()) {
                return rs.next() ? Optional.of(Estado.valueOf(rs.getString(1))) : Optional.empty();
            }
        }
    }

    private static boolean transitar(Connection conexao, String id, Estado origem, Estado destino,
            String motivo) throws SQLException {
        try (PreparedStatement update = conexao.prepareStatement(
                "UPDATE pedidos SET estado = ?, motivo = COALESCE(?, motivo), atualizado_em = now()"
                        + " WHERE id = ? AND estado = ?")) {
            update.setString(1, destino.name());
            update.setString(2, motivo);
            update.setString(3, id);
            update.setString(4, origem.name());
            return update.executeUpdate() == 1;
        }
    }

    private static String exigirMotivo(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("O motivo é obrigatório.");
        }
        return motivo;
    }
}
