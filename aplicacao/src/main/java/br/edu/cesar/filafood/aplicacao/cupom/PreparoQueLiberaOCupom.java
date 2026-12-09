package br.edu.cesar.filafood.aplicacao.cupom;

import br.edu.cesar.filafood.dominio.fidelidade.ContaDeFidelidade.MotivoDaLiberacao;

import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeDoPedidoServicoAplicacao;

import java.time.Clock;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.estoque.movimentacao.BaixaDoPreparoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.movimentacao.DevolucaoDoPreparoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.pedido.PedidoRepositorioAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.preparo.AposConcluirPreparo;
import br.edu.cesar.filafood.aplicacao.estoque.preparo.PreparoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.produto.ProdutoRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.cupom.uso.AplicacaoDoCupom;
import br.edu.cesar.filafood.dominio.estoque.ficha.FichaTecnicaRepositorio;

/**
 * Preparo da F1 com a consequência da F10 RN 6: quando o pedido não chega a ser produzido, o uso do
 * cupom é liberado na mesma transação. Isso vale para a recusa da baixa por falta de saldo (F1 RN 4)
 * e para o cancelamento do preparo com devolução (F1 RN 5), venham da tela Preparo do pedido ou da
 * fila de preparo da F11.
 *
 * <p>Decorator por herança: a F1 continua igual, e o composition root registra esta versão no lugar
 * dela. Pedido sem cupom não muda nada.
 */
public class PreparoQueLiberaOCupom extends PreparoServicoAplicacao {

    private final AplicacaoDoCupom cupons;
    private final Clock relogio;
    private final FidelidadeDoPedidoServicoAplicacao fidelidade;

    public PreparoQueLiberaOCupom(PedidoRepositorioAplicacao pedidos, FichaTecnicaRepositorio fichas,
            ProdutoRepositorioAplicacao catalogo, BaixaDoPreparoServicoAplicacao baixa,
            DevolucaoDoPreparoServicoAplicacao devolucao, AposConcluirPreparo aposConcluir, AplicacaoDoCupom cupons,
            Clock relogio) {
        this(pedidos, fichas, catalogo, baixa, devolucao, aposConcluir, cupons, relogio, null);
    }

    public PreparoQueLiberaOCupom(PedidoRepositorioAplicacao pedidos, FichaTecnicaRepositorio fichas,
            ProdutoRepositorioAplicacao catalogo, BaixaDoPreparoServicoAplicacao baixa,
            DevolucaoDoPreparoServicoAplicacao devolucao, AposConcluirPreparo aposConcluir, AplicacaoDoCupom cupons,
            Clock relogio, FidelidadeDoPedidoServicoAplicacao fidelidade) {
        super(pedidos, fichas, catalogo, baixa, devolucao, aposConcluir);
        this.cupons = cupons;
        this.relogio = relogio;
        this.fidelidade = fidelidade;
    }

    @Override
    @Transactional
    public Optional<String> iniciar(String pedidoId) {
        Optional<String> recusa = super.iniciar(pedidoId);
        recusa.ifPresent(motivo -> cupons.liberar(pedidoId, relogio.instant()));
        if (fidelidade != null && recusa.isPresent()) fidelidade.liberar(pedidoId,
                MotivoDaLiberacao.ESTOQUE_INSUFICIENTE);
        return recusa;
    }

    @Override
    @Transactional
    public void cancelar(String pedidoId) {
        super.cancelar(pedidoId);
        cupons.liberar(pedidoId, relogio.instant());
        if (fidelidade != null) fidelidade.liberar(pedidoId,
                MotivoDaLiberacao.PEDIDO_CANCELADO);
    }
}
