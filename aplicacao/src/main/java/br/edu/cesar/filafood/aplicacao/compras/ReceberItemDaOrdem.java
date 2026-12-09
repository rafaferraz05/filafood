package br.edu.cesar.filafood.aplicacao.compras;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.estoque.movimentacao.EntradaDeInsumo;
import br.edu.cesar.filafood.aplicacao.estoque.movimentacao.EntradaDeInsumoServicoAplicacao;
import br.edu.cesar.filafood.dominio.compras.ItemDaOrdem;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompra;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompraId;
import br.edu.cesar.filafood.dominio.compras.OrdensDeCompra;
import br.edu.cesar.filafood.dominio.compras.RecebimentoDoItem;
import br.edu.cesar.filafood.dominio.compras.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.estoque.insumo.Insumo;
import br.edu.cesar.filafood.dominio.estoque.insumo.InsumoRepositorio;

/**
 * Recebimento de um item da ordem (F7 RN 6) e a entrada por compra no estoque (F1 RN 3).
 *
 * <p>Contrato F7 → F1: cada recebimento chama {@link EntradaDeInsumoServicoAplicacao} com o insumo, a
 * quantidade recebida e o custo unitário gravado na ordem. O recebimento e a entrada estão na mesma
 * transação: se o estoque recusar, nada é gravado na ordem.
 */
@Service
public class ReceberItemDaOrdem {

    private final OrdensDeCompra ordens;
    private final InsumoRepositorio insumos;
    private final EntradaDeInsumoServicoAplicacao entradaNoEstoque;

    public ReceberItemDaOrdem(OrdensDeCompra ordens, InsumoRepositorio insumos,
            EntradaDeInsumoServicoAplicacao entradaNoEstoque) {
        this.ordens = ordens;
        this.insumos = insumos;
        this.entradaNoEstoque = entradaNoEstoque;
    }

    @Transactional
    public void executar(RecebimentoDeItem comando) {
        OrdemDeCompra ordem = ordens.porId(OrdemDeCompraId.de(comando.ordemId()))
                .orElseThrow(() -> new RegraDeNegocioException("ordem de compra não encontrada"));
        ItemDaOrdem item = ordem.itens().stream().filter(i -> i.id().equals(comando.itemId())).findFirst()
                .orElseThrow(() -> new RegraDeNegocioException("item da ordem não encontrado"));
        Insumo insumo = InsumosDaOrdem.obter(insumos, item.insumoId());

        RecebimentoDoItem recebimento = ordem.receber(item.id(), comando.quantidade(), insumo.isAtivo(),
                Instant.now());
        try {
            entradaNoEstoque.registrar(new EntradaDeInsumo(recebimento.insumoId().toString(),
                    recebimento.quantidade(), recebimento.custoUnitario()));
        } catch (br.edu.cesar.filafood.dominio.estoque.RegraDeNegocioException recusaDoEstoque) {
            throw new RegraDeNegocioException(recusaDoEstoque.getMessage());
        }
        ordens.salvar(ordem);
    }
}
