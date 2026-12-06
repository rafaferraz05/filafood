package br.edu.cesar.filafood.dominio.avaliacao;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Dublê em memória da porta {@link AvaliacaoRepositorio}, só para os cenários BDD. */
class AvaliacaoEmMemoria implements AvaliacaoRepositorio {

    private final List<Avaliacao> guardadas = new ArrayList<>();

    @Override
    public Optional<Avaliacao> porPedido(String pedidoId) {
        return guardadas.stream().filter(a -> a.getPedidoId().equals(pedidoId)).findFirst();
    }

    @Override
    public List<Avaliacao> daUnidade(String unidadeId) {
        return guardadas.stream().filter(a -> a.getUnidadeId().equals(unidadeId)).toList();
    }

    @Override
    public List<Avaliacao> daUnidadeComProduto(String unidadeId, String produtoId) {
        return daUnidade(unidadeId).stream().filter(a -> a.getProdutos().contains(produtoId)).toList();
    }

    @Override
    public void salvar(Avaliacao avaliacao) {
        guardadas.add(avaliacao);
    }
}
