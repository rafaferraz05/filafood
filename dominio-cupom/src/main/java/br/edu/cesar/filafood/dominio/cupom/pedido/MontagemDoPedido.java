package br.edu.cesar.filafood.dominio.cupom.pedido;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;

/**
 * Montagem do pedido (RN 2). Todo pedido tem unidade, cliente, modalidade e ao menos um item. Cada
 * item exige produto ativo e vendido na unidade, com ficha técnica (F1 RN 2) e configuração de
 * preparo (F11 RN 2), e quantidade inteira maior que zero; o mesmo produto pode ocupar mais de um
 * item. O preço do momento é gravado no item. Pedido para entrega exige endereço contido em alguma
 * zona de entrega ativa (F2).
 *
 * <p>É tudo ou nada: se um item ou o endereço falham, nenhum pedido é montado.
 */
public final class MontagemDoPedido {

    private MontagemDoPedido() {
    }

    /**
     * @param produtos produtos da unidade, por id, como a aplicação os resolveu
     * @param enderecoEmZonaAtiva se o endereço de entrega está em alguma zona ativa da unidade; é
     *        ignorado na retirada
     */
    public static PedidoMontado montar(String unidadeId, String clienteId, Modalidade modalidade,
            List<ItemSolicitado> solicitados, Map<String, ProdutoParaVenda> produtos, boolean enderecoEmZonaAtiva) {
        if (unidadeId == null || unidadeId.isBlank()) {
            throw new RegraDeNegocioException("informe a unidade do pedido");
        }
        if (clienteId == null || clienteId.isBlank()) {
            throw new RegraDeNegocioException("informe o cliente do pedido");
        }
        if (modalidade == null) {
            throw new RegraDeNegocioException("escolha entrega ou retirada");
        }
        if (solicitados == null || solicitados.isEmpty()) {
            throw new RegraDeNegocioException("adicione pelo menos um item");
        }
        List<ItemComPreco> itens = new ArrayList<>();
        for (ItemSolicitado solicitado : solicitados) {
            if (solicitado.quantidade() <= 0) {
                throw new RegraDeNegocioException("a quantidade deve ser maior que zero");
            }
            ProdutoParaVenda produto = produtos.get(solicitado.produtoId());
            if (produto == null || !produto.ativoNaUnidade()) {
                throw new RegraDeNegocioException("o produto não está no cardápio da unidade");
            }
            if (!produto.comFichaTecnica()) {
                throw new RegraDeNegocioException("o produto " + produto.nome() + " não tem ficha técnica na unidade");
            }
            if (!produto.comConfiguracaoDePreparo()) {
                throw new RegraDeNegocioException(
                        "o produto " + produto.nome() + " não tem configuração de preparo na unidade");
            }
            itens.add(new ItemComPreco(produto.produtoId(), produto.nome(), solicitado.quantidade(),
                    produto.precoVigente()));
        }
        if (modalidade == Modalidade.ENTREGA && !enderecoEmZonaAtiva) {
            throw new RegraDeNegocioException("nenhuma zona atende o endereço");
        }
        return new PedidoMontado(unidadeId, clienteId, modalidade, itens);
    }
}
