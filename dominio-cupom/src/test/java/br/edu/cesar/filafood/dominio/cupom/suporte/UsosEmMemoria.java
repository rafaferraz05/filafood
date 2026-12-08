package br.edu.cesar.filafood.dominio.cupom.suporte;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupomRepositorio;

/** Dublê da porta {@link UsoDoCupomRepositorio}. Um pedido tem no máximo um uso, como no banco. */
public class UsosEmMemoria implements UsoDoCupomRepositorio {

    private final List<UsoDoCupom> usos = new ArrayList<>();

    @Override
    public void salvar(UsoDoCupom uso) {
        usos.removeIf(existente -> existente.id().equals(uso.id()));
        if (usos.stream().anyMatch(existente -> existente.pedidoId().equals(uso.pedidoId()))) {
            throw new IllegalStateException("o pedido já tem um uso de cupom");
        }
        usos.add(uso);
    }

    @Override
    public Optional<UsoDoCupom> porPedido(String pedidoId) {
        return usos.stream().filter(uso -> uso.pedidoId().equals(pedidoId)).findFirst();
    }

    @Override
    public long ativosDoCupom(CupomId cupomId) {
        return usos.stream().filter(uso -> uso.cupomId().equals(cupomId)).filter(UsoDoCupom::isAtivo).count();
    }

    @Override
    public long ativosDoCliente(CupomId cupomId, String clienteId) {
        return usos.stream().filter(uso -> uso.cupomId().equals(cupomId))
                .filter(uso -> uso.clienteId().equals(clienteId)).filter(UsoDoCupom::isAtivo).count();
    }

    public List<UsoDoCupom> todos() {
        return List.copyOf(usos);
    }
}
