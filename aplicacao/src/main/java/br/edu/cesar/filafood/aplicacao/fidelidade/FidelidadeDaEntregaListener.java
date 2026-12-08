package br.edu.cesar.filafood.aplicacao.fidelidade;

import org.springframework.stereotype.Component;
import br.edu.cesar.filafood.aplicacao.entrega.evento.OuvinteDeEventosDeEntrega;
import br.edu.cesar.filafood.dominio.entrega.entrega.DesfechoDaFalha;
import br.edu.cesar.filafood.dominio.entrega.entrega.evento.*;
import br.edu.cesar.filafood.dominio.fidelidade.ContaDeFidelidade.MotivoDaLiberacao;

/** Barramento síncrono: uma falha aqui desfaz também a confirmação da entrega. */
@Component
public class FidelidadeDaEntregaListener implements OuvinteDeEventosDeEntrega {
    private final FidelidadeDoPedidoServicoAplicacao fidelidade;
    public FidelidadeDaEntregaListener(FidelidadeDoPedidoServicoAplicacao fidelidade) { this.fidelidade = fidelidade; }
    @Override public void ao(EventoDeEntrega evento) {
        if (evento instanceof EntregaConcluida e) fidelidade.confirmarRecebimento(e.pedido());
        if (evento instanceof EntregaFalhou e && e.desfecho() == DesfechoDaFalha.PEDIDO_CANCELADO)
            fidelidade.liberar(e.pedido(), MotivoDaLiberacao.FALHA_DEFINITIVA);
    }
}
