package br.edu.cesar.filafood.apresentacao.recorrencia;

import br.edu.cesar.filafood.aplicacao.recorrencia.PedidosRecorrentesServicoAplicacao;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
@ConditionalOnProperty(name = "filafood.recorrencia.ativa", havingValue = "true", matchIfMissing = true)
public class AgendadorDePlanos {
    private static final Logger LOG = LoggerFactory.getLogger(AgendadorDePlanos.class);
    private final PedidosRecorrentesServicoAplicacao servico;
    public AgendadorDePlanos(PedidosRecorrentesServicoAplicacao servico) { this.servico = servico; }
    @Scheduled(fixedDelayString = "${filafood.recorrencia.intervalo-ms:30000}", initialDelayString = "${filafood.recorrencia.intervalo-ms:30000}")
    public void executar() {
        String cursor = "";
        while (true) {
            var lote = servico.candidatos(cursor);
            if (lote.isEmpty()) return;
            for (var plano : lote) {
                try { servico.processar(plano.clienteId(), plano.id()); }
                catch (RuntimeException erro) {
                    LOG.warn("[recorrencia] plano={} geração desfeita; nova tentativa no próximo ciclo", plano.id(), erro);
                    try { servico.registrarFalha(plano.id(), "Não foi possível gerar o pedido. Verifique produtos, preparo e disponibilidade da unidade; nova tentativa automática hoje."); }
                    catch (RuntimeException indisponivel) { LOG.warn("[recorrencia] não foi possível registrar a falha do plano={}", plano.id()); }
                }
            }
            cursor = lote.getLast().id();
        }
    }
}
