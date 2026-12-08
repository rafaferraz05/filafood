package br.edu.cesar.filafood.dominio.cupom.pedido;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import br.edu.cesar.filafood.dominio.cupom.suporte.MundoDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.PedidoParaCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupom;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/**
 * Passos do cancelamento e da liberação do uso do cupom (F10 RN 6). O desfecho vem do domínio; a
 * liberação do uso é feita aqui como a aplicação fará, na mesma operação do cancelamento.
 */
public class CancelamentoSteps {

    private final MundoDoCupom mundo;

    public CancelamentoSteps(MundoDoCupom mundo) {
        this.mundo = mundo;
    }

    @Dado("o pedido {string} da cliente {string} enviado com o cupom {string}")
    public void enviadoComCupom(String pedido, String cliente, String codigo) {
        enviadoSemCupom(pedido, cliente);
        mundo.aplicacao.aplicar(codigo, new PedidoParaCupom(pedido, mundo.cliente, MundoDoCupom.unidade("Boa Viagem"),
                new BigDecimal("45.50"), false), MundoDoCupom.HOJE, mundo.agora());
    }

    @Dado("o pedido {string} da cliente {string} enviado sem cupom")
    public void enviadoSemCupom(String pedido, String cliente) {
        mundo.pedidoId = pedido;
        mundo.cliente = MundoDoCupom.cliente(cliente);
        mundo.ciclo = CicloDoPedido.enviado(mundo.agora());
        mundo.desfecho = null;
    }

    @Dado("a cozinha iniciou o preparo")
    public void iniciouPreparo() {
        mundo.ciclo.iniciarPreparo(mundo.agora());
    }

    @Dado("a cozinha concluiu o pedido")
    public void concluiu() {
        mundo.ciclo.concluir(mundo.agora());
    }

    @Quando("a cliente cancela o pedido por {string}")
    public void clienteCancela(String motivo) {
        cancelar(Origem.CLIENTE, motivo);
    }

    @Quando("o gestor cancela o pedido por {string}")
    public void gestorCancela(String motivo) {
        cancelar(Origem.GESTOR, motivo);
    }

    @Quando("a entrega cancela o pedido por {string}")
    public void entregaCancela(String motivo) {
        cancelar(Origem.ENTREGA, motivo);
    }

    /** A recusa por falta de saldo (F1 RN 4) libera o uso do cupom, como o cancelamento antes de concluir. */
    @Quando("a cozinha recusa o pedido por {string}")
    public void cozinhaRecusa(String motivo) {
        mundo.tentar(() -> {
            mundo.ciclo.recusar(motivo, mundo.agora());
            mundo.aplicacao.liberar(mundo.pedidoId, mundo.agora());
        });
    }

    @Então("o cancelamento é recusado com {string}")
    public void cancelamentoRecusado(String mensagem) {
        assertEquals(mensagem, mundo.mensagemDaRecusa());
    }

    @Então("o uso do cupom do pedido {string} é liberado")
    public void usoLiberado(String pedido) {
        UsoDoCupom uso = uso(pedido);
        assertFalse(uso.isAtivo(), "esperava o uso do cupom liberado");
    }

    @Então("o uso do cupom do pedido {string} continua ativo")
    public void usoAtivo(String pedido) {
        assertTrue(uso(pedido).isAtivo(), "esperava o uso do cupom ainda ativo");
    }

    @Então("o estoque não é devolvido")
    public void estoqueNaoDevolvido() {
        mundo.semRecusa();
        assertFalse(mundo.desfecho.devolverEstoque(), "não esperava devolução de estoque");
    }

    @Então("o estoque da baixa é devolvido")
    public void estoqueDevolvido() {
        mundo.semRecusa();
        assertTrue(mundo.desfecho.devolverEstoque(), "esperava a devolução do estoque da baixa");
    }

    private void cancelar(Origem quem, String motivo) {
        mundo.tentar(() -> {
            DesfechoDoCancelamento desfecho = mundo.ciclo.cancelar(quem, motivo, mundo.agora());
            mundo.desfecho = desfecho;
            if (desfecho.liberarUsoDoCupom()) {
                mundo.aplicacao.liberar(mundo.pedidoId, mundo.agora());
            }
        });
    }

    private UsoDoCupom uso(String pedido) {
        return mundo.usos.porPedido(pedido)
                .orElseThrow(() -> new AssertionError("esperava um uso do cupom no pedido " + pedido));
    }
}
