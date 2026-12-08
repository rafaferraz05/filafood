package br.edu.cesar.filafood.apresentacao.preparo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeResumo;
import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.preparo.PainelDoGestorServicoAplicacao;

/**
 * Adaptador de entrada agendado da F11 RN 6: a cada minuto confere os atrasos de todas as unidades,
 * para que o alerta seja gravado perto do momento em que o atraso passa de 15 minutos, mesmo sem
 * ninguém olhando a fila ou o painel. O alerta único por pedido impede a duplicação.
 *
 * <p>Desligado com {@code filafood.preparo.vigilancia=false}.
 */
@Component
@ConditionalOnProperty(name = "filafood.preparo.vigilancia", havingValue = "true", matchIfMissing = true)
public class VigilanciaDosAtrasos {

    private static final Logger LOG = LoggerFactory.getLogger(VigilanciaDosAtrasos.class);

    private final PainelDoGestorServicoAplicacao painel;
    private final UnidadeServicoAplicacao unidades;

    public VigilanciaDosAtrasos(PainelDoGestorServicoAplicacao painel, UnidadeServicoAplicacao unidades) {
        this.painel = painel;
        this.unidades = unidades;
    }

    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    public void vigiar() {
        for (UnidadeResumo unidade : unidades.listar()) {
            try {
                int novos = painel.vigiar(unidade.id().toString()).size();
                if (novos > 0) {
                    LOG.info("{} alerta(s) de atraso gravado(s) na unidade {}", novos, unidade.nome());
                }
            } catch (RuntimeException falha) {
                LOG.warn("vigilância de atraso falhou na unidade {}: {}", unidade.nome(), falha.getMessage());
            }
        }
    }
}
