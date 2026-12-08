package br.edu.cesar.filafood.aplicacao.preparo;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaRepositorio;
import br.edu.cesar.filafood.dominio.preparo.atraso.VigilanciaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoRepositorio;
import br.edu.cesar.filafood.dominio.preparo.fila.CargaDasEstacoes;
import br.edu.cesar.filafood.dominio.preparo.fila.EstadoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;

/**
 * Serviço de aplicação do atraso e do alerta ao gestor (F11 RN 6). A vigilância roda a cada consulta
 * da fila e do painel e também por agendamento, para que o alerta seja gravado perto do momento em
 * que o atraso passa de 15 minutos; o alerta único por pedido impede a duplicação.
 */
public class PainelDoGestorServicoAplicacao {

    private final PedidoNaCozinhaRepositorio pedidos;
    private final EstacaoRepositorio estacoes;
    private final AlertaRepositorio alertas;
    private final VigilanciaDeAtraso vigilancia;
    private final Clock relogio;

    public PainelDoGestorServicoAplicacao(PedidoNaCozinhaRepositorio pedidos, EstacaoRepositorio estacoes,
            AlertaRepositorio alertas, VigilanciaDeAtraso vigilancia, Clock relogio) {
        this.pedidos = pedidos;
        this.estacoes = estacoes;
        this.alertas = alertas;
        this.vigilancia = vigilancia;
        this.relogio = relogio;
    }

    /** Grava os alertas novos da unidade e os devolve. */
    @Transactional
    public List<AlertaDeAtraso> vigiar(String unidadeId) {
        return vigilancia.vigiar(pedidos.abertosDaUnidade(unidadeId), estacoes.daUnidade(unidadeId), relogio.instant());
    }

    @Transactional
    public PainelDaCozinha consultar(String unidadeId) {
        vigiar(unidadeId);
        Instant agora = relogio.instant();
        List<PedidoNaCozinha> abertos = pedidos.abertosDaUnidade(unidadeId);
        List<EstacaoDePreparo> daUnidade = estacoes.daUnidade(unidadeId);
        List<AlertaDeAtraso> gravados = alertas.daUnidade(unidadeId);
        Set<String> comAlerta = gravados.stream().map(AlertaDeAtraso::pedidoId).collect(Collectors.toSet());
        List<PainelDaCozinha.PedidoAtrasado> atrasados = abertos.stream().filter(pedido -> pedido.atrasadoEm(agora))
                .sorted(Comparator.comparingLong((PedidoNaCozinha pedido) -> pedido.atrasoEm(agora)).reversed())
                .map(pedido -> new PainelDaCozinha.PedidoAtrasado(pedido.pedidoId(), pedido.estado().rotulo(),
                        pedido.prazoPrometido(), pedido.atrasoEm(agora), comAlerta.contains(pedido.pedidoId())))
                .toList();
        List<PainelDaCozinha.Alerta> listaDeAlertas = gravados.stream()
                .map(alerta -> new PainelDaCozinha.Alerta(alerta.pedidoId(), alerta.registradoEm(), alerta.atrasoMinutos(),
                        alerta.nomeDaEstacao(), alerta.cargaMinutos()))
                .toList();
        List<PainelDaCozinha.CargaDaEstacao> cargas = CargaDasEstacoes.daUnidade(daUnidade, abertos).stream()
                .map(carga -> new PainelDaCozinha.CargaDaEstacao(carga.estacao().nome(), carga.estacao().capacidade(),
                        carga.estacao().isAtiva(), carga.minutos(), carga.itens()))
                .toList();
        long naFila = abertos.stream().filter(pedido -> pedido.estado() == EstadoNaCozinha.ENVIADO).count();
        long emPreparo = abertos.stream().filter(pedido -> pedido.estado() == EstadoNaCozinha.EM_PREPARO).count();
        Instant inicioDoDia = LocalDate.now(relogio).atStartOfDay(relogio.getZone()).toInstant();
        List<PainelDaCozinha.Conclusao> concluidos = pedidos.concluidosDaUnidadeDesde(unidadeId, inicioDoDia).stream()
                .map(pedido -> new PainelDaCozinha.Conclusao(pedido.pedidoId(), pedido.prazoPrometido(),
                        pedido.concluidoEm().orElseThrow(), pedido.diferencaNaConclusao().orElse(0L)))
                .toList();
        return new PainelDaCozinha(agora, atrasados, listaDeAlertas, cargas, naFila, emPreparo, concluidos);
    }
}
