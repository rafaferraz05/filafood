package br.edu.cesar.filafood.aplicacao.fidelidade;

import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.cesar.filafood.dominio.cardapio.ProdutoId;
import br.edu.cesar.filafood.dominio.cardapio.ProdutosDoCardapio;
import br.edu.cesar.filafood.dominio.fidelidade.*;

/** Integra F8 com o pedido real, na mesma transação do envio, entrega ou cancelamento. */
@Service
public class FidelidadeDoPedidoServicoAplicacao {
    private final FidelidadeServicoAplicacao fidelidade;
    private final PedidoDaFidelidadeRepositorio pedidos;
    private final ProdutosDoCardapio produtos;

    public FidelidadeDoPedidoServicoAplicacao(FidelidadeServicoAplicacao fidelidade,
            PedidoDaFidelidadeRepositorio pedidos, ProdutosDoCardapio produtos) {
        this.fidelidade = fidelidade;
        this.pedidos = pedidos;
        this.produtos = produtos;
    }

    @Transactional(readOnly = true)
    public Optional<OfertaDaRecompensa> preparar(String cliente, String resgateId, String unidade) {
        if (resgateId == null || resgateId.isBlank()) return Optional.empty();
        var resgate = fidelidade.consultarConta(cliente).resgates().get(resgateId);
        if (resgate == null) throw new RegraDeNegocioException("resgate não encontrado para este cliente");
        if (resgate.estado() != Resgate.Estado.PENDENTE)
            throw new RegraDeNegocioException("o resgate não está pendente");
        var oferta = resgate.oferta();
        produtos.porId(ProdutoId.de(oferta.produtoId()))
                .filter(p -> p.isAtivo() && p.unidadeId().equals(unidade))
                .orElseThrow(() -> new RegraDeNegocioException("a recompensa não está disponível na unidade do pedido"));
        return Optional.of(oferta);
    }

    /** Executado depois de gravar os itens pagos e seus preços. O vínculo bloqueia a conta. */
    @Transactional
    public void vincular(String cliente, String resgateId, String pedido, OfertaDaRecompensa oferta) {
        var dados = pedidos.consultar(pedido).orElseThrow(() -> new RegraDeNegocioException("pedido não encontrado"));
        if (!fidelidade.vincularResgate(cliente, resgateId, pedido, dados.clienteId(), true, true))
            throw new RegraDeNegocioException("o pedido já recebeu uma recompensa");
        pedidos.adicionarRecompensa(pedido, oferta);
    }

    /** CONCLUIDO é apenas preparo terminado: exige entrega F2 ou retirada F14 efetivamente entregue. */
    @Transactional
    public void confirmarRecebimento(String pedido) {
        pedidos.consultar(pedido).filter(PedidoDaFidelidadeRepositorio.Dados::entregue).ifPresent(dados -> {
            var conta = fidelidade.consultarConta(dados.clienteId());
            fidelidade.confirmarEntrega(dados.clienteId(), pedido, dados.valorProdutosPagos(),
                    conta.historicoDeVinculos().get(pedido));
        });
    }

    @Transactional
    public void liberar(String pedido, ContaDeFidelidade.MotivoDaLiberacao motivo) {
        pedidos.consultar(pedido).ifPresent(dados -> {
            var conta = fidelidade.consultarConta(dados.clienteId());
            String resgate = conta.historicoDeVinculos().get(pedido);
            if (resgate != null) fidelidade.liberarResgate(dados.clienteId(), resgate, pedido, motivo);
        });
    }
}
