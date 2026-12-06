package br.edu.cesar.filafood.dominio.avaliacao;

import java.util.List;
import java.util.Optional;

/** Porta de saída do agregado Avaliacao. O adaptador JPA vive na infraestrutura. */
public interface AvaliacaoRepositorio {

    Optional<Avaliacao> porPedido(String pedidoId);

    List<Avaliacao> daUnidade(String unidadeId);

    List<Avaliacao> daUnidadeComProduto(String unidadeId, String produtoId);

    void salvar(Avaliacao avaliacao);
}
