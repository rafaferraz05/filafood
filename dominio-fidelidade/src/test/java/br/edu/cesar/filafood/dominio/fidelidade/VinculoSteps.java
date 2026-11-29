package br.edu.cesar.filafood.dominio.fidelidade;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.Instant;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Quando;
import io.cucumber.java.pt.Então;

public class VinculoSteps {
    private ContaDeFidelidade conta;
    @Dado("um resgate pendente de 40 pontos numa conta que possuía 100")
    public void preparar() {
        conta = new ContaDeFidelidade("cliente");
        var agora = Instant.parse("2026-11-29T15:00:00Z");
        conta.creditarEntrega("anterior", new BigDecimal("100"), agora);
        conta.resgatar("resgate", new Recompensa("oferta", "Lanche", "produto", 1, 40, true), agora);
    }
    @Quando("vinculo esse resgate ao pedido elegível {string}")
    public void vincular(String pedido) {
        conta.vincularResgate("resgate", pedido, "cliente", true, true);
    }
    @Quando("libero esse resgate do pedido {string} por {string}")
    public void liberar(String pedido, String motivo) {
        conta.liberarResgate("resgate", pedido, ContaDeFidelidade.MotivoDaLiberacao.valueOf(motivo));
    }
    @Quando("confirmo a entrega desse resgate no pedido {string}")
    public void entregar(String pedido) { conta.concluirResgate("resgate", pedido); }
    @Então("esse resgate está {string} e a conta conserva 60 pontos e dois movimentos")
    public void estado(String estado) {
        assertEquals(Resgate.Estado.valueOf(estado), conta.resgate("resgate").orElseThrow().estado());
        assertEquals(60, conta.saldo());
        assertEquals(2, conta.extrato().size());
    }
    @Então("esse resgate continua no pedido {string}")
    public void pedido(String pedido) { assertEquals(pedido, conta.resgate("resgate").orElseThrow().pedidoId()); }
}
