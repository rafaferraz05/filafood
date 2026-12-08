package br.edu.cesar.filafood.dominio.retirada;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Porta de saída do agregado Retirada. O adaptador JPA vive na infraestrutura. */
public interface RetiradaRepositorio {

    Optional<Retirada> porPedido(String pedidoId);

    Optional<Retirada> porPedidoParaAlterar(String pedidoId);

    /** Retiradas da unidade no estado aguardando retirada, de qualquer dia. */
    List<Retirada> aguardandoDaUnidade(String unidadeId);

    List<Retirada> aguardandoDaUnidadeParaAlterar(String unidadeId);

    /** Maior número de senha já emitido pela unidade no dia, ou 0 quando ainda não houve. */
    int ultimaSenhaDoDia(String unidadeId, LocalDate dia);

    void salvar(Retirada retirada);
}
