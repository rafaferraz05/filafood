package br.edu.cesar.filafood.aplicacao.estoque.movimentacao;

import br.edu.cesar.filafood.aplicacao.estoque.pedido.PedidoRepositorioAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.pedido.PedidoParaPreparo;
import br.edu.cesar.filafood.aplicacao.estoque.preparo.BaixaDePreparo;

import java.util.List;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.estoque.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.estoque.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.estoque.consumo.NecessidadeDoPedido;
import br.edu.cesar.filafood.dominio.estoque.ficha.FichaTecnicaRepositorio;
import br.edu.cesar.filafood.dominio.estoque.ficha.ProdutoId;
import br.edu.cesar.filafood.dominio.estoque.insumo.InsumoRepositorio;

/**
 * Baixa automática ao iniciar o preparo (F1 RN 4).
 *
 * Explode a ficha técnica dos produtos do pedido, confere o saldo de todos os insumos antes de
 * gravar e só então lança as saídas, tudo na mesma transação do {@link MovimentacaoServicoAplicacao}.
 */
public class BaixaDoPreparoServicoAplicacao extends MovimentacaoServicoAplicacao<BaixaDePreparo> {

    private final PedidoRepositorioAplicacao pedidos;
    private final FichaTecnicaRepositorio fichas;

    public BaixaDoPreparoServicoAplicacao(InsumoRepositorio insumos, PedidoRepositorioAplicacao pedidos, FichaTecnicaRepositorio fichas) {
        super(insumos);
        this.pedidos = pedidos;
        this.fichas = fichas;
    }

    @Transactional
    public Optional<String> iniciar(BaixaDePreparo comando) {
        try {
            super.executar(comando);
            return Optional.empty();
        } catch (PreparoInviavel recusa) {
            // Só a montagem e a validação das linhas lançam esta recusa, antes de escrever no estoque.
            // Mantemos o lock do pedido para registrar o desfecho junto da tentativa de preparo.
            if (pedidos.recusarSeDoCliente(comando.pedidoId(), recusa.getMessage())) {
                return Optional.of(recusa.getMessage());
            }
            throw recusa;
        }
    }

    @Override
    protected List<LinhaDaMovimentacao> linhas(BaixaDePreparo comando) {
        PedidoParaPreparo pedido = pedidos.porIdParaAlterar(comando.pedidoId());
        if (pedido.estado() != EstadoDoPedido.ENVIADO) {
            throw new RegraDeNegocioException("o preparo só pode ser iniciado com o pedido enviado");
        }
        NecessidadeDoPedido necessidade = new NecessidadeDoPedido(pedido.itens(), produto -> fichas
                .porProduto(pedido.unidadeId(), ProdutoId.de(produto))
                .filter(ficha -> ficha.quantidadeDeItens() > 0)
                .orElseThrow(() -> new PreparoInviavel("produto sem ficha técnica na unidade")));
        return necessidade.linhas().stream()
                .map(linha -> new LinhaDaMovimentacao(linha.insumo(), linha.quantidade()))
                .toList();
    }

    @Override
    protected void validar(LinhaDaMovimentacao linha) {
        if (linha.insumo().saldo().compareTo(linha.quantidade()) < 0) {
            throw new PreparoInviavel("falta de saldo do insumo " + linha.insumo().nome());
        }
        if (!linha.insumo().isAtivo()) {
            throw new PreparoInviavel("o insumo está inativo");
        }
    }

    @Override
    protected void aplicar(LinhaDaMovimentacao linha, BaixaDePreparo comando) {
        linha.insumo().consumir(linha.quantidade(), comando.pedidoId());
    }

    @Override
    protected void concluir(BaixaDePreparo comando) {
        pedidos.marcarEmPreparo(comando.pedidoId());
    }

    private static class PreparoInviavel extends RegraDeNegocioException {
        private PreparoInviavel(String motivo) {
            super(motivo);
        }
    }
}
