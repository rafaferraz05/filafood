package br.edu.cesar.filafood.aplicacao.vendas;

import java.time.LocalDate;
import java.util.List;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.vendas.ConfiguracaoDoRelatorio;
import br.edu.cesar.filafood.dominio.vendas.Modalidade;
import br.edu.cesar.filafood.dominio.vendas.PainelDeVendas;
import br.edu.cesar.filafood.dominio.vendas.RelatorioDeVendas;
import br.edu.cesar.filafood.dominio.vendas.RelatorioId;
import br.edu.cesar.filafood.dominio.vendas.VendasServico;

/**
 * Serviço de aplicação da F13: fronteira transacional do painel e dos relatórios salvos. Só o gestor
 * ativo da unidade chega aqui; o funcionário vem da sessão, e a unidade é a dele (F13 RN 1).
 */
public class VendasServicoAplicacao {

    private final VendasServico servico;

    public VendasServicoAplicacao(VendasServico servico) {
        this.servico = servico;
    }

    @Transactional(readOnly = true)
    public ConfiguracaoDoRelatorio configuracao(String funcionarioId) {
        return servico.configuracao(funcionarioId);
    }

    @Transactional
    public ConfiguracaoDoRelatorio configurar(String funcionarioId, int quantidadeDoRanking) {
        return servico.configurar(funcionarioId, quantidadeDoRanking);
    }

    /** F13 RN 2 a 5: indicadores, comparação com o período anterior, ranking e dias da semana. */
    @Transactional(readOnly = true)
    public PainelDeVendas gerar(String funcionarioId, LocalDate inicio, LocalDate fim, Modalidade modalidade) {
        return servico.gerar(funcionarioId, inicio, fim, modalidade);
    }

    /** F13 RN 6: grava o painel como está agora, com nome único na unidade. */
    @Transactional
    public RelatorioDeVendas salvar(String funcionarioId, LocalDate inicio, LocalDate fim, Modalidade modalidade,
            String nome) {
        return servico.salvar(funcionarioId, inicio, fim, modalidade, nome);
    }

    @Transactional(readOnly = true)
    public List<RelatorioDeVendas> listar(String funcionarioId) {
        return servico.listar(funcionarioId);
    }

    @Transactional(readOnly = true)
    public RelatorioDeVendas abrir(String funcionarioId, RelatorioId id) {
        return servico.abrir(funcionarioId, id);
    }

    @Transactional
    public void excluir(String funcionarioId, RelatorioId id) {
        servico.excluir(funcionarioId, id);
    }
}
