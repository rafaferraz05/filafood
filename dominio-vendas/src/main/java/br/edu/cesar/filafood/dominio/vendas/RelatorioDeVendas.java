package br.edu.cesar.filafood.dominio.vendas;

import java.time.Instant;
import java.util.List;

/**
 * Relatório salvo (F13 RN 6): foto do painel no momento em que o gestor salvou. Pedidos novos não o
 * alteram. A unicidade do nome e o limite por unidade são do {@link VendasServico}, que enxerga os
 * outros relatórios da unidade.
 */
public class RelatorioDeVendas {

    private final RelatorioId id;
    private final String unidadeId;
    private final String gestorId;
    private final String nome;
    private final Periodo periodo;
    private final Modalidade modalidade;
    private final Indicadores indicadores;
    private final List<ItemDoRanking> ranking;
    private final Instant salvoEm;

    private RelatorioDeVendas(RelatorioId id, String unidadeId, String gestorId, String nome, Periodo periodo,
            Modalidade modalidade, Indicadores indicadores, List<ItemDoRanking> ranking, Instant salvoEm) {
        this.id = id;
        this.unidadeId = unidadeId;
        this.gestorId = gestorId;
        this.nome = nome;
        this.periodo = periodo;
        this.modalidade = modalidade;
        this.indicadores = indicadores;
        this.ranking = List.copyOf(ranking);
        this.salvoEm = salvoEm;
    }

    public static String validarNome(String nome) {
        if (nome == null) {
            throw new RegraDeNegocioException("informe o nome do relatório");
        }
        if (nome.isBlank()) {
            throw new RegraDeNegocioException("o nome do relatório não pode conter apenas espaços");
        }
        var limpo = nome.strip();
        if (limpo.length() < 3 || limpo.length() > 60) {
            throw new RegraDeNegocioException("o nome do relatório deve ter de 3 a 60 caracteres");
        }
        return limpo;
    }

    public static RelatorioDeVendas salvar(RelatorioId id, String gestorId, String nome, PainelDeVendas painel,
            Instant agora) {
        var nomeValido = validarNome(nome);
        if (painel.indicadores().semVendas()) {
            throw new RegraDeNegocioException("relatório sem pedidos no período não pode ser salvo");
        }
        return new RelatorioDeVendas(id, painel.unidadeId(), gestorId, nomeValido, painel.periodo(),
                painel.modalidade(), painel.indicadores(), painel.ranking(), agora);
    }

    /** Reconstitui a partir da persistência, sem repetir as validações. */
    public static RelatorioDeVendas reconstituir(RelatorioId id, String unidadeId, String gestorId, String nome,
            Periodo periodo, Modalidade modalidade, Indicadores indicadores, List<ItemDoRanking> ranking,
            Instant salvoEm) {
        return new RelatorioDeVendas(id, unidadeId, gestorId, nome, periodo, modalidade, indicadores, ranking,
                salvoEm);
    }

    public RelatorioId getId() {
        return id;
    }

    public String getUnidadeId() {
        return unidadeId;
    }

    public String getGestorId() {
        return gestorId;
    }

    public String getNome() {
        return nome;
    }

    public Periodo getPeriodo() {
        return periodo;
    }

    public Modalidade getModalidade() {
        return modalidade;
    }

    public Indicadores getIndicadores() {
        return indicadores;
    }

    public List<ItemDoRanking> getRanking() {
        return ranking;
    }

    public Instant getSalvoEm() {
        return salvoEm;
    }
}
