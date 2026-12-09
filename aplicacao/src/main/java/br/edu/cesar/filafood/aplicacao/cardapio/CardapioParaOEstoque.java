package br.edu.cesar.filafood.aplicacao.cardapio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import br.edu.cesar.filafood.aplicacao.estoque.produto.ProdutoRepositorioAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.produto.ProdutoResumo;
import br.edu.cesar.filafood.dominio.cardapio.ProdutosDoCardapio;

/**
 * Contrato da F6 com a F1: a ficha técnica e o preparo leem os produtos da unidade pelo cardápio.
 * O id é o mesmo do item do pedido (tabela `produto`), e o preço é o vigente hoje (F6 RN 4).
 * Produtos inativos continuam na lista, para a ficha poder ser mantida e pedidos antigos mostrarem o nome.
 */
public class CardapioParaOEstoque implements ProdutoRepositorioAplicacao {

    private final ProdutosDoCardapio produtos;
    private final Clock relogio;

    public CardapioParaOEstoque(ProdutosDoCardapio produtos, Clock relogio) {
        this.produtos = produtos;
        this.relogio = relogio;
    }

    @Override
    public List<ProdutoResumo> daUnidade(String unidadeId) {
        LocalDate hoje = LocalDate.now(relogio);
        return produtos.daUnidade(unidadeId).stream()
                .map(produto -> new ProdutoResumo(produto.id().toString(), produto.nome(),
                        produto.precoVigenteEm(hoje)))
                .toList();
    }
}
