package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.cupom;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupomRepositorio;

/** Implementação JPA da porta {@link UsoDoCupomRepositorio}. */
@Component
class UsoDoCupomRepositorioJpa implements UsoDoCupomRepositorio {

    private final UsoCupomJpaRepository repositorio;
    private final CupomMapper mapeador;

    UsoDoCupomRepositorioJpa(UsoCupomJpaRepository repositorio, CupomMapper mapeador) {
        this.repositorio = repositorio;
        this.mapeador = mapeador;
    }

    @Override
    public void salvar(UsoDoCupom uso) {
        UsoCupomJpa entidade = repositorio.findById(uso.id()).orElseGet(() -> mapeador.novaEntidade(uso));
        uso.liberadoEm().ifPresent(entidade::liberar);
        repositorio.save(entidade);
    }

    @Override
    public Optional<UsoDoCupom> porPedido(String pedidoId) {
        return repositorio.findByPedidoId(UUID.fromString(pedidoId)).map(mapeador::paraDominio);
    }

    @Override
    public long ativosDoCupom(CupomId cupomId) {
        return repositorio.countByCupomIdAndLiberadoEmIsNull(cupomId.valor());
    }

    @Override
    public long ativosDoCliente(CupomId cupomId, String clienteId) {
        return repositorio.countByCupomIdAndClienteIdAndLiberadoEmIsNull(cupomId.valor(), UUID.fromString(clienteId));
    }
}
