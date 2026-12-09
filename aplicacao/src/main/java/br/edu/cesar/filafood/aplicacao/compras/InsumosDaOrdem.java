package br.edu.cesar.filafood.aplicacao.compras;

import java.util.UUID;

import br.edu.cesar.filafood.dominio.compras.OrdemDeCompra;
import br.edu.cesar.filafood.dominio.compras.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.estoque.insumo.Insumo;
import br.edu.cesar.filafood.dominio.estoque.insumo.InsumoId;
import br.edu.cesar.filafood.dominio.estoque.insumo.InsumoRepositorio;

/** Cruza o insumo da ordem com o estoque (F1), por id, para o agregado receber só id e estado. */
final class InsumosDaOrdem {

    private InsumosDaOrdem() {
    }

    static Insumo obter(InsumoRepositorio insumos, UUID insumoId) {
        return insumos.porId(new InsumoId(insumoId))
                .orElseThrow(() -> new RegraDeNegocioException("insumo não encontrado"));
    }

    static OrdemDeCompra.ItemSolicitado solicitado(InsumoRepositorio insumos, ItemParaOrdem item) {
        if (item.insumoId() == null || item.insumoId().isBlank()) {
            throw new RegraDeNegocioException("informe o insumo");
        }
        Insumo insumo = obter(insumos, UUID.fromString(item.insumoId()));
        return new OrdemDeCompra.ItemSolicitado(insumo.id().valor(), insumo.isAtivo(), item.quantidade());
    }
}
