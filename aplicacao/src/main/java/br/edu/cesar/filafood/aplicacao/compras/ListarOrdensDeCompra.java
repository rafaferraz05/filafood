package br.edu.cesar.filafood.aplicacao.compras;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.estoque.Quantidade;
import br.edu.cesar.filafood.dominio.compras.Fornecedor;
import br.edu.cesar.filafood.dominio.compras.Fornecedores;
import br.edu.cesar.filafood.dominio.compras.ItemDaOrdem;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompra;
import br.edu.cesar.filafood.dominio.compras.OrdensDeCompra;
import br.edu.cesar.filafood.dominio.estoque.insumo.Insumo;
import br.edu.cesar.filafood.dominio.estoque.insumo.InsumoRepositorio;

/**
 * Leitura das ordens de compra da unidade (F7 RN 5 e RN 6). Nome e unidade de medida do insumo vêm do
 * estoque e o nome do fornecedor do cadastro, cruzados por id.
 */
@Service
public class ListarOrdensDeCompra {

    private final OrdensDeCompra ordens;
    private final Fornecedores fornecedores;
    private final InsumoRepositorio insumos;

    public ListarOrdensDeCompra(OrdensDeCompra ordens, Fornecedores fornecedores, InsumoRepositorio insumos) {
        this.ordens = ordens;
        this.fornecedores = fornecedores;
        this.insumos = insumos;
    }

    @Transactional(readOnly = true)
    public List<OrdemDeCompraDetalhe> executar(String unidadeId) {
        Map<String, Insumo> insumosDaUnidade = insumos.doEstoqueDaUnidade(unidadeId).stream()
                .collect(Collectors.toMap(insumo -> insumo.id().toString(), Function.identity()));
        Map<String, String> nomeDoFornecedor = fornecedores.todos().stream()
                .collect(Collectors.toMap(f -> f.id().toString(), Fornecedor::nome));
        return ordens.daUnidade(unidadeId).stream()
                .map(ordem -> detalhe(ordem, insumosDaUnidade, nomeDoFornecedor))
                .toList();
    }

    private static OrdemDeCompraDetalhe detalhe(OrdemDeCompra ordem, Map<String, Insumo> insumos,
            Map<String, String> nomeDoFornecedor) {
        List<OrdemDeCompraDetalhe.Item> itens = ordem.itens().stream()
                .map(item -> item(item, insumos.get(item.insumoId().toString())))
                .sorted(Comparator.comparing(OrdemDeCompraDetalhe.Item::insumoNome, String.CASE_INSENSITIVE_ORDER))
                .toList();
        List<OrdemDeCompraDetalhe.Transicao> transicoes = ordem.transicoes().stream()
                .map(t -> new OrdemDeCompraDetalhe.Transicao(t.estado().rotulo(), t.em()))
                .toList();
        List<OrdemDeCompraDetalhe.Recebimento> recebimentos = ordem.recebimentos().stream()
                .map(r -> {
                    Insumo insumo = insumos.get(r.insumoId().toString());
                    return new OrdemDeCompraDetalhe.Recebimento(nome(insumo, r.insumoId().toString()),
                            medida(insumo), Quantidade.escala(r.quantidade()), r.custoUnitario(), r.registradoEm());
                })
                .toList();
        return new OrdemDeCompraDetalhe(
                ordem.id().toString(),
                ordem.fornecedorId().toString(),
                nomeDoFornecedor.getOrDefault(ordem.fornecedorId().toString(), "fornecedor removido"),
                ordem.estado().rotulo(),
                ordem.transicoes().isEmpty() ? null : ordem.transicoes().get(0).em(),
                ordem.valorTotal(),
                ordem.podeSerAlterada(),
                ordem.podeSerCancelada(),
                ordem.podeReceber(),
                itens,
                transicoes,
                recebimentos);
    }

    private static OrdemDeCompraDetalhe.Item item(ItemDaOrdem item, Insumo insumo) {
        return new OrdemDeCompraDetalhe.Item(
                item.id(),
                item.insumoId().toString(),
                nome(insumo, item.insumoId().toString()),
                medida(insumo),
                Quantidade.escala(item.quantidade()),
                item.precoUnitario(),
                Quantidade.escala(item.quantidadeRecebida()),
                Quantidade.escala(item.pendente()),
                item.valor());
    }

    private static String nome(Insumo insumo, String id) {
        return insumo == null ? "insumo " + id.substring(0, 8) : insumo.nome();
    }

    private static String medida(Insumo insumo) {
        return insumo == null ? "" : insumo.unidadeDeMedida();
    }
}
