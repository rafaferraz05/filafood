package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.vendas;

import java.math.BigDecimal;

import br.edu.cesar.filafood.dominio.vendas.ItemDoRanking;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Linha do ranking gravada com o relatório salvo (F13 RN 6): o que o gestor viu naquele momento. */
@Embeddable
public class ItemDoRelatorioJpa {

    @Column(nullable = false)
    private int posicao;

    @Column(name = "produto_id", nullable = false, length = 100)
    private String produtoId;

    @Column(nullable = false, length = 200)
    private String produto;

    @Column(nullable = false)
    private int quantidade;

    @Column(name = "receita_bruta", nullable = false, precision = 19, scale = 2)
    private BigDecimal receitaBruta;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal participacao;

    protected ItemDoRelatorioJpa() {
    }

    ItemDoRelatorioJpa(ItemDoRanking item) {
        posicao = item.posicao();
        produtoId = item.produtoId();
        produto = item.produto();
        quantidade = item.quantidade();
        receitaBruta = item.receitaBruta();
        participacao = item.participacao();
    }

    ItemDoRanking paraDominio() {
        return new ItemDoRanking(posicao, produtoId, produto, quantidade, receitaBruta, participacao);
    }
}
