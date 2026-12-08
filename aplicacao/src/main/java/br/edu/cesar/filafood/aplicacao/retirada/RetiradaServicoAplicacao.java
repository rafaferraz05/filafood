package br.edu.cesar.filafood.aplicacao.retirada;

import br.edu.cesar.filafood.dominio.fidelidade.ContaDeFidelidade.MotivoDaLiberacao;

import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeDoPedidoServicoAplicacao;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.retirada.Retirada;
import br.edu.cesar.filafood.dominio.retirada.RetiradaRepositorio;
import br.edu.cesar.filafood.dominio.retirada.RetiradaServico;

/**
 * Serviço de aplicação da F14. Faz a ponte entre os pedidos do atendimento e do preparo e a senha
 * de retirada: {@link #pedidoEnviado} e {@link #pedidoConcluido} são chamados por eles.
 */
public class RetiradaServicoAplicacao {

    private final RetiradaServico servico;
    private final RetiradaRepositorio repositorio;
    private final ClientesDosPedidos clientes;
    private final Clock relogio;
    private final FidelidadeDoPedidoServicoAplicacao fidelidade;

    public RetiradaServicoAplicacao(RetiradaServico servico, RetiradaRepositorio repositorio,
            ClientesDosPedidos clientes, Clock relogio) {
        this(servico, repositorio, clientes, relogio, null);
    }

    public RetiradaServicoAplicacao(RetiradaServico servico, RetiradaRepositorio repositorio,
            ClientesDosPedidos clientes, Clock relogio, FidelidadeDoPedidoServicoAplicacao fidelidade) {
        this.servico = servico;
        this.repositorio = repositorio;
        this.clientes = clientes;
        this.relogio = relogio;
        this.fidelidade = fidelidade;
    }

    /** F14 RN 1: pedido de retirada enviado recebe a senha do dia. Pedido de entrega não tem senha. */
    @Transactional
    public void pedidoEnviado(String pedidoId, String unidadeId, boolean pedidoDeRetirada) {
        if (pedidoDeRetirada) {
            servico.emitirSenha(pedidoId, unidadeId, true);
        }
    }

    /** F14 RN 2: o preparo concluído de um pedido com senha o coloca na lista de chamada. */
    @Transactional
    public void pedidoConcluido(String pedidoId) {
        if (repositorio.porPedido(pedidoId).isPresent()) {
            servico.marcarPronto(pedidoId);
        }
    }

    @Transactional
    public Optional<SenhaDoPedido> senhaDoPedido(String pedidoId) {
        return repositorio.porPedido(pedidoId).map(r -> new SenhaDoPedido(r.getSenha().toString(), r.getEstado()));
    }

    /** F14 RN 2 e RN 4: do mais antigo para o mais recente, com o aviso de pedido não retirado. */
    @Transactional
    public List<ItemDaChamada> listaDeChamada(String unidadeId) {
        var agora = relogio.instant();
        return servico.listaDeChamada(unidadeId).stream().map(r -> paraItem(r, agora)).toList();
    }

    /** F14 RN 3: o atendente confere a senha e entrega o produto. */
    @Transactional
    public void entregar(String unidadeId, String senha, String funcionarioId) {
        var retirada = servico.entregar(unidadeId, senha, funcionarioId);
        if (fidelidade != null) fidelidade.confirmarRecebimento(retirada.getPedidoId());
    }

    /** F14 RN 5: tira da lista um pedido que o cliente não vai retirar. */
    @Transactional
    public void remover(String unidadeId, String senha, String funcionarioId) {
        var retirada = servico.remover(unidadeId, senha, funcionarioId);
        if (fidelidade != null) fidelidade.liberar(retirada.getPedidoId(),
                MotivoDaLiberacao.FALHA_DEFINITIVA);
    }

    private ItemDaChamada paraItem(Retirada retirada, Instant agora) {
        return new ItemDaChamada(retirada.getPedidoId(), retirada.getSenha().toString(),
                clientes.nomeDoCliente(retirada.getPedidoId()).orElse(""), retirada.minutosAguardando(agora),
                retirada.naoRetirado(agora));
    }
}
