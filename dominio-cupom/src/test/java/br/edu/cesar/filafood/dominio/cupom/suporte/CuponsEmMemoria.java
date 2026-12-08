package br.edu.cesar.filafood.dominio.cupom.suporte;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomRepositorio;

/** Dublê da porta {@link CupomRepositorio} para os cenários. */
public class CuponsEmMemoria implements CupomRepositorio {

    private final Map<CupomId, Cupom> cupons = new LinkedHashMap<>();

    @Override
    public void salvar(Cupom cupom) {
        cupons.put(cupom.id(), cupom);
    }

    @Override
    public Optional<Cupom> porId(CupomId id) {
        return Optional.ofNullable(cupons.get(id));
    }

    @Override
    public Optional<Cupom> porCodigo(String codigo) {
        return cupons.values().stream().filter(cupom -> cupom.codigo().equals(codigo)).findFirst();
    }

    @Override
    public Optional<Cupom> porCodigoParaAplicar(String codigo) {
        return porCodigo(codigo);
    }

    @Override
    public List<Cupom> todos() {
        return new ArrayList<>(cupons.values());
    }
}
