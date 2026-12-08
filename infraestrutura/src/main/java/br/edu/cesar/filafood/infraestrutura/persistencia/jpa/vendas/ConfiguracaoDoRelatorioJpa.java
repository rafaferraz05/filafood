package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.vendas;

import br.edu.cesar.filafood.dominio.vendas.ConfiguracaoDoRelatorio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Quantos produtos o ranking mostra, uma configuração por unidade (F13 RN 5). */
@Entity
@Table(name = "relatorio_configuracao")
public class ConfiguracaoDoRelatorioJpa {

    @Id
    @Column(name = "unidade_id", length = 100)
    private String unidadeId;

    @Column(name = "quantidade_ranking", nullable = false)
    private int quantidadeDoRanking;

    protected ConfiguracaoDoRelatorioJpa() {
    }

    ConfiguracaoDoRelatorioJpa(ConfiguracaoDoRelatorio configuracao) {
        unidadeId = configuracao.unidadeId();
        quantidadeDoRanking = configuracao.quantidadeDoRanking();
    }

    void atualizar(ConfiguracaoDoRelatorio configuracao) {
        quantidadeDoRanking = configuracao.quantidadeDoRanking();
    }

    ConfiguracaoDoRelatorio paraDominio() {
        return new ConfiguracaoDoRelatorio(unidadeId, quantidadeDoRanking);
    }
}
