package br.edu.cesar.filafood.dominio.preparo.atraso;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.CargaDasEstacoes;
import br.edu.cesar.filafood.dominio.preparo.fila.CargaDasEstacoes.Carga;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;

/**
 * Atraso e alerta ao gestor (RN 6). O pedido está atrasado quando está enviado ou em preparo e a
 * hora atual passou do prazo prometido. Quando o atraso passa de 15 minutos, grava-se um alerta, uma
 * única vez por pedido, com a estação de maior carga da unidade no momento. Pedido concluído,
 * recusado ou cancelado deixa de gerar alerta.
 */
public class VigilanciaDeAtraso {

    /** Atraso tolerado, em minutos; o alerta só sai quando o atraso passa dele. */
    public static final long TOLERANCIA_MINUTOS = 15;

    private final AlertaRepositorio alertas;

    public VigilanciaDeAtraso(AlertaRepositorio alertas) {
        if (alertas == null) {
            throw new IllegalArgumentException("o repositório de alertas é obrigatório");
        }
        this.alertas = alertas;
    }

    /** Avalia os pedidos da unidade e grava os alertas novos, que são devolvidos. */
    public List<AlertaDeAtraso> vigiar(Collection<PedidoNaCozinha> pedidos, Collection<EstacaoDePreparo> estacoes,
            Instant agora) {
        List<AlertaDeAtraso> novos = new ArrayList<>();
        for (PedidoNaCozinha pedido : pedidos) {
            avaliar(pedido, pedidos, estacoes, agora).ifPresent(alerta -> {
                alertas.salvar(alerta);
                novos.add(alerta);
            });
        }
        return novos;
    }

    Optional<AlertaDeAtraso> avaliar(PedidoNaCozinha pedido, Collection<PedidoNaCozinha> pedidos,
            Collection<EstacaoDePreparo> estacoes, Instant agora) {
        long atraso = pedido.atrasoEm(agora);
        if (atraso <= TOLERANCIA_MINUTOS || alertas.existeParaPedido(pedido.pedidoId())) {
            return Optional.empty();
        }
        Optional<Carga> maior = estacaoDeMaiorCarga(estacoes, pedidos);
        return Optional.of(new AlertaDeAtraso(UUID.randomUUID(), pedido.pedidoId(), pedido.unidadeId(), agora, atraso,
                maior.map(carga -> carga.estacao().id()).orElse(null),
                maior.map(carga -> carga.estacao().nome()).orElse(""),
                maior.map(Carga::minutos).orElse(0)));
    }

    /** Maior carga entre as estações ativas da unidade; no empate, a de nome que vem primeiro. */
    public static Optional<Carga> estacaoDeMaiorCarga(Collection<EstacaoDePreparo> estacoes,
            Collection<PedidoNaCozinha> pedidos) {
        return CargaDasEstacoes.daUnidade(estacoes, pedidos).stream()
                .filter(carga -> carga.estacao().isAtiva())
                .max(Comparator.comparingInt(Carga::minutos)
                        .thenComparing(carga -> carga.estacao().nome(), Comparator.reverseOrder()));
    }
}
