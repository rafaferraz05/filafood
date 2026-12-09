package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.vendas;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.vendas.Indicadores;
import br.edu.cesar.filafood.dominio.vendas.Modalidade;
import br.edu.cesar.filafood.dominio.vendas.Periodo;
import br.edu.cesar.filafood.dominio.vendas.RelatorioDeVendas;
import br.edu.cesar.filafood.dominio.vendas.RelatorioId;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Relatório de vendas salvo (F13 RN 6 e RN 7): fotografia dos indicadores e do ranking, sem refazer a conta. */
@Entity
@Table(name = "relatorio_vendas")
public class RelatorioVendasJpa {

    @Id
    @Column(length = 100)
    private String id;

    @Column(name = "unidade_id", nullable = false, length = 100, updatable = false)
    private String unidadeId;

    @Column(name = "gestor_id", nullable = false, length = 100, updatable = false)
    private String gestorId;

    @Column(nullable = false, length = 60, updatable = false)
    private String nome;

    @Column(name = "periodo_inicio", nullable = false, updatable = false)
    private LocalDate periodoInicio;

    @Column(name = "periodo_fim", nullable = false, updatable = false)
    private LocalDate periodoFim;

    @Column(nullable = false, length = 10, updatable = false)
    private String modalidade;

    @Column(nullable = false, updatable = false)
    private int pedidos;

    @Column(name = "receita_liquida", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal receitaLiquida;

    @Column(name = "ticket_medio", precision = 19, scale = 2, updatable = false)
    private BigDecimal ticketMedio;

    @Column(nullable = false, updatable = false)
    private int itens;

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal descontos;

    @Column(name = "receita_bruta", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal receitaBruta;

    @Column(name = "salvo_em", nullable = false, updatable = false)
    private Instant salvoEm;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "relatorio_vendas_item", joinColumns = @JoinColumn(name = "relatorio_id"))
    @OrderBy("posicao")
    private List<ItemDoRelatorioJpa> ranking = new ArrayList<>();

    protected RelatorioVendasJpa() {
    }

    RelatorioVendasJpa(RelatorioDeVendas relatorio) {
        id = relatorio.getId().toString();
        unidadeId = relatorio.getUnidadeId();
        gestorId = relatorio.getGestorId();
        nome = relatorio.getNome();
        periodoInicio = relatorio.getPeriodo().inicio();
        periodoFim = relatorio.getPeriodo().fim();
        modalidade = relatorio.getModalidade().name();
        Indicadores indicadores = relatorio.getIndicadores();
        pedidos = indicadores.pedidos();
        receitaLiquida = indicadores.receitaLiquida();
        ticketMedio = indicadores.ticketMedio();
        itens = indicadores.itens();
        descontos = indicadores.descontos();
        receitaBruta = indicadores.receitaBruta();
        salvoEm = relatorio.getSalvoEm();
        relatorio.getRanking().forEach(item -> ranking.add(new ItemDoRelatorioJpa(item)));
    }

    RelatorioDeVendas paraDominio() {
        return RelatorioDeVendas.reconstituir(new RelatorioId(UUID.fromString(id)), unidadeId, gestorId, nome,
                new Periodo(periodoInicio, periodoFim), Modalidade.valueOf(modalidade),
                new Indicadores(pedidos, receitaLiquida, ticketMedio, itens, descontos, receitaBruta),
                ranking.stream().map(ItemDoRelatorioJpa::paraDominio).toList(), salvoEm);
    }
}
