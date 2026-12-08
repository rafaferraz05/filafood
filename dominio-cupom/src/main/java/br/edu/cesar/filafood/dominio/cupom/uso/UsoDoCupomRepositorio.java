package br.edu.cesar.filafood.dominio.cupom.uso;

import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;

/** Porta de persistência dos usos do cupom. A unicidade por pedido também é garantida no banco. */
public interface UsoDoCupomRepositorio {

    void salvar(UsoDoCupom uso);

    Optional<UsoDoCupom> porPedido(String pedidoId);

    /** Usos ainda não liberados do cupom, em toda a rede. */
    long ativosDoCupom(CupomId cupomId);

    /** Usos ainda não liberados do cupom por um cliente. */
    long ativosDoCliente(CupomId cupomId, String clienteId);
}
