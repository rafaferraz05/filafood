package br.edu.cesar.filafood.dominio.cupom.cupom;

import java.util.List;
import java.util.Optional;

/** Porta de persistência do agregado Cupom. */
public interface CupomRepositorio {

    void salvar(Cupom cupom);

    Optional<Cupom> porId(CupomId id);

    /** Busca pelo código já normalizado ({@link Cupom#normalizarCodigo}). */
    Optional<Cupom> porCodigo(String codigo);

    /**
     * Mesmo que {@link #porCodigo}, mas segura o cupom até o fim da operação, para que dois pedidos
     * não usem a última vaga do limite ao mesmo tempo (RN 3).
     */
    Optional<Cupom> porCodigoParaAplicar(String codigo);

    List<Cupom> todos();
}
