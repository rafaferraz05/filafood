package br.edu.cesar.filafood.aplicacao.compras;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.compras.Fornecedor;
import br.edu.cesar.filafood.dominio.compras.Fornecedores;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompra;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompraId;
import br.edu.cesar.filafood.dominio.compras.OrdensDeCompra;
import br.edu.cesar.filafood.dominio.compras.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.estoque.insumo.InsumoRepositorio;

/**
 * Alterações da ordem de compra (F7 RN 5): itens só em rascunho, envio e cancelamento. Cada transição
 * grava data e hora no agregado.
 */
@Service
public class AlterarOrdemDeCompra {

    private final OrdensDeCompra ordens;
    private final Fornecedores fornecedores;
    private final InsumoRepositorio insumos;

    public AlterarOrdemDeCompra(OrdensDeCompra ordens, Fornecedores fornecedores, InsumoRepositorio insumos) {
        this.ordens = ordens;
        this.fornecedores = fornecedores;
        this.insumos = insumos;
    }

    @Transactional
    public void incluirItem(String ordemId, ItemParaOrdem item) {
        OrdemDeCompra ordem = ordem(ordemId);
        ordem.incluirItem(fornecedor(ordem), InsumosDaOrdem.solicitado(insumos, item));
        ordens.salvar(ordem);
    }

    @Transactional
    public void alterarQuantidade(String ordemId, UUID itemId, BigDecimal quantidade) {
        OrdemDeCompra ordem = ordem(ordemId);
        ordem.alterarQuantidade(fornecedor(ordem), itemId, quantidade);
        ordens.salvar(ordem);
    }

    @Transactional
    public void removerItem(String ordemId, UUID itemId) {
        OrdemDeCompra ordem = ordem(ordemId);
        ordem.removerItem(itemId);
        ordens.salvar(ordem);
    }

    @Transactional
    public void enviar(String ordemId) {
        OrdemDeCompra ordem = ordem(ordemId);
        ordem.enviar(Instant.now());
        ordens.salvar(ordem);
    }

    @Transactional
    public void cancelar(String ordemId) {
        OrdemDeCompra ordem = ordem(ordemId);
        ordem.cancelar(Instant.now());
        ordens.salvar(ordem);
    }

    private OrdemDeCompra ordem(String ordemId) {
        return ordens.porId(OrdemDeCompraId.de(ordemId))
                .orElseThrow(() -> new RegraDeNegocioException("ordem de compra não encontrada"));
    }

    private Fornecedor fornecedor(OrdemDeCompra ordem) {
        return fornecedores.porId(ordem.fornecedorId())
                .orElseThrow(() -> new RegraDeNegocioException("fornecedor não encontrado"));
    }
}
