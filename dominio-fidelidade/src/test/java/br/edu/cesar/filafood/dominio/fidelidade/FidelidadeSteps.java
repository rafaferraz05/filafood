package br.edu.cesar.filafood.dominio.fidelidade;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.Instant;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Quando;
import io.cucumber.java.pt.Então;

/** Estado novo por cenário. Todos os efeitos são executados no domínio de src/main. */
public class FidelidadeSteps {
    private static final Instant AGORA = Instant.parse("2026-11-29T15:00:00Z");
    private ContaDeFidelidade conta;
    private Recompensa recompensa;
    private String erro;

    @Dado("uma conta do cliente {string} com {long} pontos de uma entrega anterior")
    public void conta(String cliente, long saldo) {
        conta = new ContaDeFidelidade(cliente);
        if (saldo > 0) conta.creditarEntrega("anterior", BigDecimal.valueOf(saldo), AGORA);
    }
    @Dado("uma recompensa ativa de {int} produto por {long} pontos")
    public void recompensa(int quantidade, long custo) {
        recompensa = new Recompensa("REC01", "Clássico", "produto-1", quantidade, custo, true);
    }
    @Quando("confirmo a entrega {string} com valor líquido de produtos {string} por {int} vezes")
    public void entrega(String pedido, String valor, int vezes) {
        tentar(() -> { for (int i = 0; i < vezes; i++) conta.creditarEntrega(pedido, new BigDecimal(valor), AGORA); });
    }
    @Quando("confirmo o resgate {string} por {int} vezes")
    public void resgatar(String id, int vezes) {
        tentar(() -> { for (int i = 0; i < vezes; i++) conta.resgatar(id, recompensa, AGORA); });
    }
    @Quando("cancelo o resgate {string} por {int} vezes")
    public void cancelar(String id, int vezes) {
        tentar(() -> { for (int i = 0; i < vezes; i++) conta.cancelarResgate(id, AGORA); });
    }
    @Quando("desativo a recompensa")
    public void desativar() { recompensa.desativar(); }
    @Quando("excluo a recompensa")
    public void excluir() { recompensa.excluir(); }
    @Quando("edito a recompensa para nome {string} quantidade {int} e custo {long}")
    public void editar(String nome, int quantidade, long custo) {
        tentar(() -> recompensa.editar(nome, "produto-1", quantidade, custo, true));
    }
    @Então("o saldo deve ser {long} pontos")
    public void saldo(long esperado) { assertEquals(esperado, conta.saldo()); }
    @Então("devem existir {int} resgates e {int} movimentações")
    public void contagens(int resgates, int movimentos) {
        assertEquals(resgates, conta.resgates().size());
        assertEquals(movimentos, conta.extrato().size());
    }
    @Então("o resgate {string} deve estar {string} com custo {long}")
    public void estado(String id, String estado, long custo) {
        var resgate = conta.resgate(id).orElseThrow();
        assertEquals(Resgate.Estado.valueOf(estado), resgate.estado());
        assertEquals(custo, resgate.oferta().custoEmPontos());
    }
    @Então("a operação deve ser recusada com {string}")
    public void recusa(String mensagem) { assertEquals(mensagem, erro); }
    @Então("a operação deve terminar sem recusa")
    public void sucesso() { assertNull(erro); }
    @Então("a oferta deve manter nome {string} quantidade {int} custo {long} e estado {string}")
    public void oferta(String nome, int quantidade, long custo, String estado) {
        assertEquals(nome, recompensa.oferta().nome());
        assertEquals(quantidade, recompensa.oferta().quantidade());
        assertEquals(custo, recompensa.oferta().custoEmPontos());
        assertEquals(Recompensa.Estado.valueOf(estado), recompensa.estado());
    }
    @Então("a recompensa não deve aparecer no catálogo")
    public void foraDoCatalogo() { assertFalse(recompensa.apareceNoCatalogo()); }

    private void tentar(Runnable operacao) {
        erro = null;
        try { operacao.run(); }
        catch (RegraDeNegocioException recusa) { erro = recusa.getMessage(); }
    }
}
