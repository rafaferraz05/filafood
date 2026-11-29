package br.edu.cesar.filafood.parte2.persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Baixa de estoque com consistência forte, feita pelo próprio Postgres.
 *
 * <p>Cada insumo é baixado por um UPDATE condicional: {@code saldo = saldo - q WHERE saldo >= q}.
 * Duas réplicas que disputam o mesmo insumo serializam no lock da linha; a que chega depois
 * reavalia o {@code WHERE} sobre o saldo já atualizado (READ COMMITTED do Postgres), então
 * não existe a janela "li 1, você leu 1, os dois baixaram" de um SELECT seguido de UPDATE.
 *
 * <p>Os insumos são baixados sempre em ordem alfabética. Assim dois pedidos com os mesmos
 * insumos em ordens diferentes (Pão+Carne e Carne+Pão) pegam os locks na mesma sequência e
 * não entram em deadlock.
 *
 * <p>Não faz commit nem rollback: roda na transação de quem chama, para que a baixa e o
 * registro de idempotência (frente B) sejam gravados juntos. Se {@link #baixar} devolver
 * {@code false}, quem chama deve fazer rollback, desfazendo as linhas já baixadas.
 */
public final class BaixaDeEstoque {

    private static final String BAIXAR =
            "UPDATE estoque SET saldo = saldo - ? WHERE insumo = ? AND saldo >= ?";

    /**
     * Baixa todos os insumos do pedido na transação aberta em {@code conexao}.
     *
     * @return {@code true} se todos os insumos tinham saldo; {@code false} no primeiro insumo
     *         sem saldo (ou inexistente). Nesse caso a transação deve ser desfeita por quem chama.
     */
    public boolean baixar(Connection conexao, List<ItemDoPedido> itens) throws SQLException {
        if (conexao.getAutoCommit()) {
            throw new IllegalStateException(
                    "A baixa precisa de uma transação aberta (autoCommit desligado).");
        }
        try (PreparedStatement update = conexao.prepareStatement(BAIXAR)) {
            for (Map.Entry<String, Integer> necessidade : necessidadePorInsumo(itens).entrySet()) {
                update.setInt(1, necessidade.getValue());
                update.setString(2, necessidade.getKey());
                update.setInt(3, necessidade.getValue());
                if (update.executeUpdate() == 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Soma os itens por insumo; o TreeMap dá a ordem fixa (alfabética) dos locks. */
    static TreeMap<String, Integer> necessidadePorInsumo(List<ItemDoPedido> itens) {
        TreeMap<String, Integer> necessidade = new TreeMap<>();
        for (ItemDoPedido item : itens) {
            necessidade.merge(item.insumo(), item.quantidade(), Integer::sum);
        }
        return necessidade;
    }
}
