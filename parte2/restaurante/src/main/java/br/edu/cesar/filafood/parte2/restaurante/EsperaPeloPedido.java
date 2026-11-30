package br.edu.cesar.filafood.parte2.restaurante;

import br.edu.cesar.filafood.parte2.mensageria.MensagemDoPedido;
import br.edu.cesar.filafood.parte2.restaurante.ConsumidorDePedidos.Resultado;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Atenua a janela entre publicação no broker e commit da central.
 * Uma tentativa imediata + até cinco novas tentativas, precedidas por pausas de 50 ms.
 * Cada chamada do consumidor abre/fecha sua própria transação; não há conexão retida na pausa.
 * Não publica mensagens nem altera o cabeçalho de tentativas do retry RabbitMQ.
 */
final class EsperaPeloPedido {
    static final int NOVAS_TENTATIVAS = 5;
    static final long INTERVALO_MS = 50;
    @FunctionalInterface interface Processamento {
        Resultado processar(MensagemDoPedido mensagem) throws SQLException;
    }
    @FunctionalInterface interface Pausa {
        void aguardar(long milissegundos) throws InterruptedException;
    }
    private final Processamento processamento;
    private final Pausa pausa;

    EsperaPeloPedido(ConsumidorDePedidos consumidor) { this(consumidor::processar, Thread::sleep); }
    EsperaPeloPedido(Processamento processamento, Pausa pausa) {
        this.processamento = Objects.requireNonNull(processamento);
        this.pausa = Objects.requireNonNull(pausa);
    }
    Resultado processar(MensagemDoPedido mensagem) throws SQLException, InterruptedException {
        Resultado resultado = processamento.processar(mensagem);
        for (int tentativa = 1; resultado == Resultado.PEDIDO_NAO_VISIVEL && tentativa <= NOVAS_TENTATIVAS; tentativa++) {
            System.out.printf("[restaurante] pedido=%s ainda não visível; tentativaLocal=%d/%d esperaMs=%d%n",
                    mensagem.id(), tentativa, NOVAS_TENTATIVAS, INTERVALO_MS);
            pausa.aguardar(INTERVALO_MS);
            resultado = processamento.processar(mensagem);
        }
        return resultado;
    }
}
