package br.edu.cesar.filafood.aplicacao.compras;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Ordem de compra pronta para a tela (F7 RN 5 e RN 6): itens com o nome do insumo lido do estoque,
 * histórico de transições e recebimentos, e o que o gestor pode fazer no estado atual.
 */
public record OrdemDeCompraDetalhe(
        String id,
        String fornecedorId,
        String fornecedorNome,
        String estado,
        Instant criadaEm,
        BigDecimal valorTotal,
        boolean podeSerAlterada,
        boolean podeSerCancelada,
        boolean podeReceber,
        List<Item> itens,
        List<Transicao> transicoes,
        List<Recebimento> recebimentos) {

    public record Item(UUID itemId, String insumoId, String insumoNome, String unidadeDeMedida,
            BigDecimal quantidade, BigDecimal precoUnitario, BigDecimal recebida, BigDecimal pendente,
            BigDecimal valor) {
    }

    public record Transicao(String estado, Instant em) {
    }

    public record Recebimento(String insumoNome, String unidadeDeMedida, BigDecimal quantidade,
            BigDecimal custoUnitario, Instant em) {
    }
}
