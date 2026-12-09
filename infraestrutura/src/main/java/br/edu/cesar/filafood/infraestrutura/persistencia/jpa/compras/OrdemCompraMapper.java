package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.compras;

import java.util.List;

import br.edu.cesar.filafood.dominio.compras.EstadoDaOrdem;
import br.edu.cesar.filafood.dominio.compras.FornecedorId;
import br.edu.cesar.filafood.dominio.compras.ItemDaOrdem;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompra;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompraId;
import br.edu.cesar.filafood.dominio.compras.RecebimentoDoItem;
import br.edu.cesar.filafood.dominio.compras.TransicaoDaOrdem;

public final class OrdemCompraMapper {

    private OrdemCompraMapper() {
    }

    public static OrdemDeCompra paraDominio(OrdemCompraJpa jpa) {
        List<ItemDaOrdem> itens = jpa.getItens().stream()
                .map(item -> ItemDaOrdem.reconstituir(item.getId(), item.getInsumoId(), item.getQuantidade(),
                        item.getPrecoUnitario(), item.getQuantidadeRecebida()))
                .toList();
        List<TransicaoDaOrdem> transicoes = jpa.getTransicoes().stream()
                .map(t -> new TransicaoDaOrdem(t.getId(), EstadoDaOrdem.valueOf(t.getEstado()), t.getEm()))
                .toList();
        List<RecebimentoDoItem> recebimentos = jpa.getRecebimentos().stream()
                .map(r -> new RecebimentoDoItem(r.getId(), r.getItemId(), r.getInsumoId(), r.getQuantidade(),
                        r.getCustoUnitario(), r.getRegistradoEm()))
                .toList();
        return OrdemDeCompra.reconstituir(
                new OrdemDeCompraId(jpa.getId()),
                jpa.getUnidadeId().toString(),
                new FornecedorId(jpa.getFornecedorId()),
                EstadoDaOrdem.valueOf(jpa.getEstado()),
                itens, transicoes, recebimentos);
    }

    public static OrdemCompraJpa paraJpa(OrdemDeCompra dominio) {
        OrdemCompraJpa jpa = new OrdemCompraJpa(dominio.id().valor(),
                java.util.UUID.fromString(dominio.unidadeId()), dominio.fornecedorId().valor(),
                dominio.estado().name(), dominio.transicoes().get(0).em());
        atualizar(jpa, dominio);
        return jpa;
    }

    /** Copia o estado do agregado para a entidade gerenciada, sem recriá-la. */
    public static void atualizar(OrdemCompraJpa jpa, OrdemDeCompra dominio) {
        jpa.mudarEstado(dominio.estado().name());
        jpa.sincronizarItens(dominio.itens().stream()
                .map(item -> new ItemOrdemCompraJpa(item.id(), jpa, item.insumoId(), item.quantidade(),
                        item.precoUnitario(), item.quantidadeRecebida()))
                .toList());
        jpa.acrescentarHistorico(
                dominio.transicoes().stream()
                        .map(t -> new OrdemCompraTransicaoJpa(t.id(), jpa, t.estado().name(), t.em()))
                        .toList(),
                dominio.recebimentos().stream()
                        .map(r -> new RecebimentoOrdemCompraJpa(r.id(), jpa, r.itemId(), r.insumoId(),
                                r.quantidade(), r.custoUnitario(), r.registradoEm()))
                        .toList());
    }
}
