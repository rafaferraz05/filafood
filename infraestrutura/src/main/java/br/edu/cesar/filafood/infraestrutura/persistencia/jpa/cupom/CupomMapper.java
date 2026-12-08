package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.cupom;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;
import br.edu.cesar.filafood.dominio.cupom.cupom.DadosDoCupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.TipoDeCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupom;

/** Mapeamento explícito entre o domínio da F10 e as entidades JPA. */
@Component
public class CupomMapper {

    public Cupom paraDominio(CupomJpa entidade) {
        Set<String> unidades = entidade.unidades().stream().map(UUID::toString).collect(Collectors.toSet());
        return Cupom.reconstituir(new CupomId(entidade.id()), new DadosDoCupom(entidade.codigo(),
                TipoDeCupom.valueOf(entidade.tipo()), entidade.valor(), entidade.inicio(), entidade.fim(),
                entidade.valorMinimo(), entidade.limiteTotal(), entidade.limitePorCliente(), unidades,
                entidade.descontoMaximo(), entidade.somentePrimeiroPedido()), "ATIVO".equals(entidade.estado()));
    }

    public CupomJpa novaEntidade(Cupom cupom) {
        return new CupomJpa(cupom.id().valor());
    }

    public void atualizar(CupomJpa entidade, Cupom cupom) {
        entidade.atualizar(cupom.codigo(), cupom.tipo().name(), cupom.valor(), cupom.inicio(), cupom.fim(),
                cupom.valorMinimo(), cupom.limiteTotal(), cupom.limitePorCliente(),
                cupom.descontoMaximo().orElse(null), cupom.somentePrimeiroPedido(),
                cupom.isAtivo() ? "ATIVO" : "DESATIVADO",
                cupom.unidades().stream().map(UUID::fromString).collect(Collectors.toSet()));
    }

    public UsoDoCupom paraDominio(UsoCupomJpa entidade) {
        return UsoDoCupom.reconstituir(entidade.id(), new CupomId(entidade.cupomId()), entidade.pedidoId().toString(),
                entidade.clienteId().toString(), entidade.registradoEm(), entidade.liberadoEm());
    }

    public UsoCupomJpa novaEntidade(UsoDoCupom uso) {
        return new UsoCupomJpa(uso.id(), uso.cupomId().valor(), UUID.fromString(uso.pedidoId()),
                UUID.fromString(uso.clienteId()), uso.registradoEm());
    }
}
