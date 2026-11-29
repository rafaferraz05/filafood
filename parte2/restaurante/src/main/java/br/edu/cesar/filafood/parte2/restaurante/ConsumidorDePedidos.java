package br.edu.cesar.filafood.parte2.restaurante;

import br.edu.cesar.filafood.parte2.mensageria.MensagemDoPedido;
import br.edu.cesar.filafood.parte2.persistencia.BaixaDeEstoque;
import br.edu.cesar.filafood.parte2.persistencia.Pedidos;
import br.edu.cesar.filafood.parte2.persistencia.Pedidos.Estado;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import javax.sql.DataSource;

public final class ConsumidorDePedidos {

    public enum Resultado {
        CONCLUIDO, RECUSADO, DUPLICADO, JA_ENCERRADO, PEDIDO_NAO_VISIVEL
    }

    private final DataSource banco;
    private final Pedidos pedidos = new Pedidos();
    private final BaixaDeEstoque estoque = new BaixaDeEstoque();

    public ConsumidorDePedidos(DataSource banco) {
        this.banco = banco;
    }

    public Resultado processar(MensagemDoPedido mensagem) throws SQLException {
        try (Connection conexao = banco.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                Resultado resultado = processarNaTransacao(conexao, mensagem);
                if (resultado == Resultado.PEDIDO_NAO_VISIVEL) {
                    conexao.rollback();
                } else {
                    conexao.commit();
                }
                return resultado;
            } catch (SQLException | RuntimeException erro) {
                try {
                    conexao.rollback();
                } catch (SQLException falhaNoRollback) {
                    erro.addSuppressed(falhaNoRollback);
                }
                throw erro;
            }
        }
    }

    private Resultado processarNaTransacao(Connection conexao, MensagemDoPedido mensagem)
            throws SQLException {
        String id = mensagem.id();
        var estado = bloquearPedido(conexao, id);
        if (estado.isEmpty()) {
            return Resultado.PEDIDO_NAO_VISIVEL;
        }

        if (!registrarMensagem(conexao, id)) {
            return Resultado.DUPLICADO;
        }

        switch (estado.get()) {
            case CANCELADO, RECUSADO, CONCLUIDO -> {
                return Resultado.JA_ENCERRADO;
            }
            case EM_PREPARO -> throw new SQLException("Pedido já em preparo: " + id);
            case ENVIADO -> {
                var antesDoPreparo = conexao.setSavepoint();

                if (!pedidos.iniciarPreparo(conexao, id)) {
                    throw new SQLException("Não foi possível iniciar o preparo: " + id);
                }

                if (!estoque.baixar(conexao, mensagem.itens())) {
                    conexao.rollback(antesDoPreparo);
                    if (!pedidos.recusar(conexao, id, "Estoque insuficiente.")) {
                        throw new SQLException("Não foi possível recusar o pedido: " + id);
                    }
                    return Resultado.RECUSADO;
                }

                if (!pedidos.concluir(conexao, id)) {
                    throw new SQLException("Não foi possível concluir o pedido: " + id);
                }
                return Resultado.CONCLUIDO;
            }
        }

        throw new SQLException("Estado do pedido não reconhecido: " + id);
    }

    private Optional<Estado> bloquearPedido(Connection conexao, String id) throws SQLException {
        String sql = "SELECT estado FROM pedidos WHERE id = ? FOR UPDATE";
        try (var consulta = conexao.prepareStatement(sql)) {
            consulta.setString(1, id);
            try (var linhas = consulta.executeQuery()) {
                if (linhas.next()) {
                    return Optional.of(Estado.valueOf(linhas.getString("estado")));
                }
                return Optional.empty();
            }
        }
    }

    private boolean registrarMensagem(Connection conexao, String id) throws SQLException {
        String sql = """
                INSERT INTO mensagem_processada (pedido_id)
                VALUES (?)
                ON CONFLICT (pedido_id) DO NOTHING
                """;
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setString(1, id);
            return comando.executeUpdate() == 1;
        }
    }
}