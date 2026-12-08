package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.cupom;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomRepositorio;

/** Implementação JPA da porta {@link CupomRepositorio}. */
@Component
class CupomRepositorioJpa implements CupomRepositorio {

    private final CupomJpaRepository repositorio;
    private final CupomMapper mapeador;

    CupomRepositorioJpa(CupomJpaRepository repositorio, CupomMapper mapeador) {
        this.repositorio = repositorio;
        this.mapeador = mapeador;
    }

    @Override
    public void salvar(Cupom cupom) {
        CupomJpa entidade = repositorio.findById(cupom.id().valor()).orElseGet(() -> mapeador.novaEntidade(cupom));
        mapeador.atualizar(entidade, cupom);
        repositorio.save(entidade);
    }

    @Override
    public Optional<Cupom> porId(CupomId id) {
        return repositorio.findById(id.valor()).map(mapeador::paraDominio);
    }

    @Override
    public Optional<Cupom> porCodigo(String codigo) {
        return repositorio.findByCodigo(codigo).map(mapeador::paraDominio);
    }

    @Override
    public Optional<Cupom> porCodigoParaAplicar(String codigo) {
        return repositorio.bloquearPorCodigo(codigo).map(mapeador::paraDominio);
    }

    @Override
    public List<Cupom> todos() {
        return repositorio.findAllByOrderByCodigoAsc().stream().map(mapeador::paraDominio).toList();
    }
}
