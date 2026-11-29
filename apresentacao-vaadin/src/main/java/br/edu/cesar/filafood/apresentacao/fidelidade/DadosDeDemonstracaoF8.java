package br.edu.cesar.filafood.apresentacao.fidelidade;

import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao;
import java.math.BigDecimal;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Massa de demonstração explícita; não representa integração com uma entrega real. */
@Component
@Profile("dev & f8-demo")
public class DadosDeDemonstracaoF8 implements ApplicationRunner {
    private final FidelidadeServicoAplicacao servico;
    private final Environment ambiente;
    public DadosDeDemonstracaoF8(FidelidadeServicoAplicacao servico, Environment ambiente) {
        this.servico = servico; this.ambiente = ambiente;
    }
    @Override public void run(ApplicationArguments argumentos) {
        DemonstracaoDaFidelidade.exigir(ambiente);
        servico.confirmarEntrega(DemonstracaoDaFidelidade.CLIENTE, "demonstracao-f8-credito-inicial", new BigDecimal("100.00"), null);
        System.getLogger(getClass().getName()).log(System.Logger.Level.INFO,
                "F8: crédito SIMULADO de 100 pontos para o cliente de demonstração. Reiniciar não repete o crédito.");
    }
}
