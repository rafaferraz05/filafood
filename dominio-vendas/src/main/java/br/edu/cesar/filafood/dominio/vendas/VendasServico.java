package br.edu.cesar.filafood.dominio.vendas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Serviço de domínio do painel de vendas: gera o painel (RN 1 a 5) e mantém os relatórios salvos
 * (RN 6 e 7). Só lê pedidos; o que ele grava são relatórios e a configuração da unidade.
 * Não conhece Spring: é instanciado no composition root da apresentação.
 */
public class VendasServico {

    public static final int LIMITE_DE_RELATORIOS = 30;

    private final PedidosContados pedidos;
    private final FuncionariosDaUnidade funcionarios;
    private final ConfiguracaoDoRelatorioRepositorio configuracoes;
    private final RelatorioRepositorio relatorios;
    private final Clock relogio;

    public VendasServico(PedidosContados pedidos, FuncionariosDaUnidade funcionarios,
            ConfiguracaoDoRelatorioRepositorio configuracoes, RelatorioRepositorio relatorios, Clock relogio) {
        if (pedidos == null || funcionarios == null || configuracoes == null || relatorios == null
                || relogio == null) {
            throw new IllegalArgumentException("todas as dependências são obrigatórias");
        }
        this.pedidos = pedidos;
        this.funcionarios = funcionarios;
        this.configuracoes = configuracoes;
        this.relatorios = relatorios;
        this.relogio = relogio;
    }

    /** F13 RN 1: só o gestor ativo consulta, e só a unidade em que está vinculado. */
    FuncionarioDaUnidade exigirGestor(String funcionarioId) {
        return funcionarios.porId(funcionarioId)
                .filter(FuncionarioDaUnidade::ehGestorAtivo)
                .orElseThrow(() -> new RegraDeNegocioException(
                        "só o gestor da unidade pode consultar o relatório de vendas"));
    }

    public ConfiguracaoDoRelatorio configuracao(String funcionarioId) {
        var gestor = exigirGestor(funcionarioId);
        return configuracoes.daUnidade(gestor.unidadeId())
                .orElseGet(() -> ConfiguracaoDoRelatorio.padrao(gestor.unidadeId()));
    }

    public ConfiguracaoDoRelatorio configurar(String funcionarioId, int quantidadeDoRanking) {
        var gestor = exigirGestor(funcionarioId);
        var nova = new ConfiguracaoDoRelatorio(gestor.unidadeId(), quantidadeDoRanking);
        configuracoes.salvar(nova);
        return nova;
    }

    public PainelDeVendas gerar(String funcionarioId, LocalDate inicio, LocalDate fim, Modalidade modalidade) {
        var gestor = exigirGestor(funcionarioId);
        var filtro = modalidade == null ? Modalidade.TODAS : modalidade;
        var periodo = Periodo.de(inicio, fim, LocalDate.now(relogio));
        var unidade = gestor.unidadeId();

        var contados = pedidos.concluidosDaUnidade(unidade, periodo.inicio(), periodo.fim(), filtro);
        var anterior = periodo.anterior();
        var contadosAnteriores = pedidos.concluidosDaUnidade(unidade, anterior.inicio(), anterior.fim(), filtro);

        var indicadores = Indicadores.de(contados);
        var comparacao = Comparacao.de(anterior, indicadores, Indicadores.de(contadosAnteriores));
        var quantidade = configuracoes.daUnidade(unidade)
                .orElseGet(() -> ConfiguracaoDoRelatorio.padrao(unidade)).quantidadeDoRanking();
        return new PainelDeVendas(unidade, periodo, filtro, indicadores, comparacao,
                RankingDeProdutos.de(contados, quantidade), VendasPorDiaDaSemana.de(contados, periodo));
    }

    /** F13 RN 6: grava o painel como está agora, com nome único na unidade e no máximo 30 por unidade. */
    public RelatorioDeVendas salvar(String funcionarioId, LocalDate inicio, LocalDate fim, Modalidade modalidade,
            String nome) {
        var gestor = exigirGestor(funcionarioId);
        var painel = gerar(funcionarioId, inicio, fim, modalidade);
        var relatorio = RelatorioDeVendas.salvar(RelatorioId.novo(), funcionarioId, nome, painel,
                relogio.instant());
        if (relatorios.existeComNome(gestor.unidadeId(), relatorio.getNome())) {
            throw new RegraDeNegocioException("já existe um relatório com este nome");
        }
        if (relatorios.daUnidade(gestor.unidadeId()).size() >= LIMITE_DE_RELATORIOS) {
            throw new RegraDeNegocioException("a unidade já tem " + LIMITE_DE_RELATORIOS
                    + " relatórios salvos; exclua um para salvar outro");
        }
        relatorios.salvar(relatorio);
        return relatorio;
    }

    /** F13 RN 7: relatórios da própria unidade, do mais recente para o mais antigo. */
    public List<RelatorioDeVendas> listar(String funcionarioId) {
        return relatorios.daUnidade(exigirGestor(funcionarioId).unidadeId());
    }

    public RelatorioDeVendas abrir(String funcionarioId, RelatorioId id) {
        var gestor = exigirGestor(funcionarioId);
        return relatorios.porId(id)
                .filter(r -> r.getUnidadeId().equals(gestor.unidadeId()))
                .orElseThrow(() -> new RegraDeNegocioException("relatório não encontrado"));
    }

    /** Apaga só o relatório e seus itens gravados, nunca pedidos ou produtos. */
    public void excluir(String funcionarioId, RelatorioId id) {
        var relatorio = abrir(funcionarioId, id);
        relatorios.excluir(relatorio.getId());
    }
}
