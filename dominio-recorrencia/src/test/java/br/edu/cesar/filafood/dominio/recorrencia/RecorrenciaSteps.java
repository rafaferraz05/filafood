package br.edu.cesar.filafood.dominio.recorrencia;

import static org.junit.jupiter.api.Assertions.*;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Quando;
import io.cucumber.java.pt.Então;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public class RecorrenciaSteps {
    private PlanoRecorrente plano;
    private Ocorrencia resultado;
    private String erro;
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private Instant instante(String texto) { return LocalDateTime.parse(texto).atZone(FUSO).toInstant(); }
    @Dado("um plano confirmado de dois Clássicos às segundas quartas e sextas com limite 45")
    public void plano() {
        var agenda = new AgendaSemanal(Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                LocalDate.of(2026, 10, 21), LocalTime.of(10, 0), LocalTime.NOON, LocalTime.of(13, 0), FUSO);
        plano = new PlanoRecorrente("RC01", "cliente", "Almoço", "endereco-1",
                List.of(new ItemDoPlano("classico", 2)), agenda, new BigDecimal("45"), instante("2026-10-20T09:00"));
    }
    @Quando("avalio a ocorrência de {string} em {string} com preço unitário {string}")
    public void avaliar(String data, String agora, String preco) {
        erro = null;
        try { resultado = plano.avaliarOcorrencia(LocalDate.parse(data),
                Map.of("classico", new BigDecimal(preco)), instante(agora)); }
        catch (RegraDeRecorrenciaException e) { erro = e.getMessage(); }
    }
    @Quando("registro para a ocorrência de {string} o pedido {string}")
    public void registrar(String data, String pedido) { resultado = plano.registrarPedido(LocalDate.parse(data), pedido); }
    @Quando("pauso esse plano em {string}")
    public void pausar(String agora) { plano.pausar(instante(agora)); }
    @Quando("retomo esse plano em {string}")
    public void retomar(String agora) { plano.retomar(instante(agora)); }
    @Quando("cancelo esse plano em {string}")
    public void cancelar(String agora) { plano.cancelar(instante(agora)); }
    @Quando("pulo a data {string} em {string}")
    public void pular(String data, String agora) { plano.pular(LocalDate.parse(data), instante(agora)); }
    @Então("a ocorrência fica {string} com total de produtos {string}")
    public void resultado(String estado, String total) {
        assertNull(erro);
        assertEquals(Ocorrencia.Estado.valueOf(estado), resultado.estado());
        assertEquals(0, new BigDecimal(total).compareTo(resultado.totalProdutos()));
    }
    @Então("existe apenas uma ocorrência no histórico e o pedido registrado é {string}")
    public void unico(String pedido) {
        assertEquals(1, plano.historico().size());
        assertEquals(pedido, plano.historico().get(0).pedidoId());
    }
    @Então("a próxima ocorrência consultada em {string} é {string}")
    public void proxima(String agora, String esperada) {
        assertEquals(List.of(instante(esperada)), plano.proximasOcorrencias(instante(agora), 1));
    }
    @Então("o plano permanece {string}")
    public void estado(String esperado) { assertEquals(PlanoRecorrente.Estado.valueOf(esperado), plano.estado()); }
    @Então("a avaliação é recusada com {string}")
    public void erro(String esperado) { assertEquals(esperado, erro); }
    @Então("a ocorrência não autoriza pedido e informa limite excedido")
    public void bloqueio() {
        assertTrue(plano.autorizacoesPendentes().isEmpty());
        assertNull(resultado.pedidoId());
        assertEquals("o valor dos produtos excede o limite do plano", resultado.motivo());
    }
}
