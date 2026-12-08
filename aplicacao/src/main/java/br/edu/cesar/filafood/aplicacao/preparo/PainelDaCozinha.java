package br.edu.cesar.filafood.aplicacao.preparo;

import java.time.Instant;
import java.util.List;

/**
 * Tela Painel do gestor (F11 RN 6): pedidos atrasados, alertas gravados, carga por estação e a
 * conclusão real comparada ao prazo prometido.
 */
public record PainelDaCozinha(Instant consultadoEm, List<PedidoAtrasado> atrasados, List<Alerta> alertas,
        List<CargaDaEstacao> cargas, long naFila, long emPreparo, List<Conclusao> concluidosHoje) {

    public record PedidoAtrasado(String pedidoId, String estado, Instant prazoPrometido, long atrasoMinutos,
            boolean comAlerta) {
    }

    public record Alerta(String pedidoId, Instant registradoEm, long atrasoMinutos, String estacao, int cargaMinutos) {
    }

    public record CargaDaEstacao(String estacao, int capacidade, boolean ativa, int cargaMinutos, long itens) {
    }

    /** Conclusão real comparada ao prazo prometido; diferença positiva é conclusão depois do prazo. */
    public record Conclusao(String pedidoId, Instant prazoPrometido, Instant concluidoEm, long diferencaMinutos) {
    }
}
