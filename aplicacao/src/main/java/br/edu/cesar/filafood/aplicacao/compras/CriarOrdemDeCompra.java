package br.edu.cesar.filafood.aplicacao.compras;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.compras.Fornecedor;
import br.edu.cesar.filafood.dominio.compras.FornecedorId;
import br.edu.cesar.filafood.dominio.compras.Fornecedores;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompra;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompraId;
import br.edu.cesar.filafood.dominio.compras.OrdensDeCompra;
import br.edu.cesar.filafood.dominio.compras.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.estoque.insumo.InsumoRepositorio;

/**
 * Cria a ordem de compra em rascunho (F7 RN 5). O estado de cada insumo vem do estoque (F1) e o preço é
 * copiado do catálogo do fornecedor pelo próprio agregado.
 */
@Service
public class CriarOrdemDeCompra {

    private final Fornecedores fornecedores;
    private final OrdensDeCompra ordens;
    private final InsumoRepositorio insumos;

    public CriarOrdemDeCompra(Fornecedores fornecedores, OrdensDeCompra ordens, InsumoRepositorio insumos) {
        this.fornecedores = fornecedores;
        this.ordens = ordens;
        this.insumos = insumos;
    }

    @Transactional
    public String executar(NovaOrdemDeCompra comando) {
        if (comando.fornecedorId() == null || comando.fornecedorId().isBlank()) {
            throw new RegraDeNegocioException("informe o fornecedor");
        }
        Fornecedor fornecedor = fornecedores.porId(FornecedorId.de(comando.fornecedorId()))
                .orElseThrow(() -> new RegraDeNegocioException("fornecedor não encontrado"));
        List<OrdemDeCompra.ItemSolicitado> itens = comando.itens() == null ? List.of()
                : comando.itens().stream().map(item -> InsumosDaOrdem.solicitado(insumos, item)).toList();
        OrdemDeCompra ordem = OrdemDeCompra.criar(OrdemDeCompraId.nova(), comando.unidadeId(), fornecedor, itens,
                Instant.now());
        ordens.salvar(ordem);
        return ordem.id().toString();
    }
}
