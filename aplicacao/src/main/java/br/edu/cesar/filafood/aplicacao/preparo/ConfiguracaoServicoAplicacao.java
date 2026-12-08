package br.edu.cesar.filafood.aplicacao.preparo;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.cardapio.Produto;
import br.edu.cesar.filafood.dominio.cardapio.ProdutosDoCardapio;
import br.edu.cesar.filafood.dominio.estoque.ficha.FichaTecnicaRepositorio;
import br.edu.cesar.filafood.dominio.estoque.ficha.ProdutoId;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoServico;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoRepositorio;

/**
 * Serviço de aplicação da tela Preparo dos produtos (F11 RN 2). Cruza os contextos por id: o produto
 * vem do cardápio (F6), a ficha técnica do estoque (F1) e a configuração da cozinha (F11).
 */
public class ConfiguracaoServicoAplicacao {

    private final ConfiguracaoServico configuracoes;
    private final EstacaoRepositorio estacoes;
    private final ProdutosDoCardapio produtos;
    private final FichaTecnicaRepositorio fichas;

    public ConfiguracaoServicoAplicacao(ConfiguracaoServico configuracoes, EstacaoRepositorio estacoes,
            ProdutosDoCardapio produtos, FichaTecnicaRepositorio fichas) {
        this.configuracoes = configuracoes;
        this.estacoes = estacoes;
        this.produtos = produtos;
        this.fichas = fichas;
    }

    @Transactional(readOnly = true)
    public List<ProdutoDoPreparo> listar(String unidadeId) {
        Map<EstacaoId, EstacaoDePreparo> daUnidade = estacoes.daUnidade(unidadeId).stream()
                .collect(Collectors.toMap(EstacaoDePreparo::id, Function.identity()));
        return produtos.daUnidade(unidadeId).stream().filter(Produto::isAtivo)
                .sorted(Comparator.comparing(Produto::nome))
                .map(produto -> linha(unidadeId, produto, daUnidade)).toList();
    }

    @Transactional
    public void definir(String unidadeId, String produtoId, String estacaoId, int tempoMinutos) {
        configuracoes.definir(unidadeId, produtoId, estacaoId == null || estacaoId.isBlank() ? null
                : EstacaoId.de(estacaoId), tempoMinutos);
    }

    private ProdutoDoPreparo linha(String unidadeId, Produto produto, Map<EstacaoId, EstacaoDePreparo> estacoes) {
        String id = produto.id().toString();
        Optional<ConfiguracaoDePreparo> configuracao = configuracoes.doProduto(unidadeId, id);
        Optional<EstacaoDePreparo> estacao = configuracao.map(c -> estacoes.get(c.estacaoId()));
        boolean comFicha = fichas.porProduto(unidadeId, ProdutoId.de(id)).filter(f -> f.quantidadeDeItens() > 0)
                .isPresent();
        ProdutoDoPreparo.Situacao situacao;
        if (configuracao.isEmpty() || estacao.isEmpty()) {
            situacao = ProdutoDoPreparo.Situacao.SEM_CONFIGURACAO;
        } else if (!estacao.get().isAtiva()) {
            situacao = ProdutoDoPreparo.Situacao.ESTACAO_INATIVA;
        } else if (!comFicha) {
            situacao = ProdutoDoPreparo.Situacao.SEM_FICHA_TECNICA;
        } else {
            situacao = ProdutoDoPreparo.Situacao.PODE_SER_VENDIDO;
        }
        return new ProdutoDoPreparo(id, produto.nome(), estacao.map(e -> e.id().toString()), estacao.map(EstacaoDePreparo::nome),
                configuracao.map(ConfiguracaoDePreparo::tempoUnitarioMinutos), situacao);
    }
}
