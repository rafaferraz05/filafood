package br.edu.cesar.filafood.dominio.cupom.validacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.suporte.MundoDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.PedidoParaCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupom;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos da validação e da aplicação do cupom (F10 RN 3). */
public class ValidacaoSteps {

    private final MundoDoCupom mundo;

    public ValidacaoSteps(MundoDoCupom mundo) {
        this.mundo = mundo;
    }

    @Dado("nenhum pedido anterior da cliente {string}")
    public void semPedidoAnterior(String cliente) {
        mundo.pedidosAnteriores.remove(MundoDoCupom.cliente(cliente));
    }

    @Dado("o pedido anterior {string} da cliente {string} {string}")
    public void pedidoAnterior(String pedido, String cliente, String estado) {
        mundo.pedidosAnteriores.computeIfAbsent(MundoDoCupom.cliente(cliente), chave -> new HashMap<>())
                .put(pedido, estadoPeloRotulo(estado));
    }

    @Dado("o cupom {string} com {int} usos de outros clientes")
    public void usosDeOutros(String codigo, int usos) {
        Cupom cupom = mundo.cupom(codigo);
        for (int i = 0; i < usos; i++) {
            mundo.usos.salvar(new UsoDoCupom(UUID.randomUUID(), cupom.id(), MundoDoCupom.novoPedido(),
                    "outro-cliente-" + i, mundo.agora()));
        }
    }

    @Dado("a cliente {string} já usou o cupom {string} {int} vez(es)")
    public void clienteJaUsou(String cliente, String codigo, int vezes) {
        Cupom cupom = mundo.cupom(codigo);
        for (int i = 0; i < vezes; i++) {
            mundo.usos.salvar(new UsoDoCupom(UUID.randomUUID(), cupom.id(), MundoDoCupom.novoPedido(),
                    MundoDoCupom.cliente(cliente), mundo.agora()));
        }
    }

    @Dado("o uso do cupom da cliente {string} foi liberado")
    public void usoLiberado(String cliente) {
        mundo.usos.todos().stream().filter(uso -> uso.clienteId().equals(MundoDoCupom.cliente(cliente)))
                .filter(UsoDoCupom::isAtivo)
                .forEach(uso -> mundo.aplicacao.liberar(uso.pedidoId(), mundo.agora()));
    }

    @Quando("a cliente {string} envia o pedido {string} de {double} na unidade {string} com o cupom {string}")
    public void envia(String cliente, String pedido, double subtotal, String unidade, String codigo) {
        mundo.aceito = null;
        mundo.pedidoId = pedido;
        mundo.cliente = MundoDoCupom.cliente(cliente);
        PedidoParaCupom paraCupom = new PedidoParaCupom(pedido, MundoDoCupom.cliente(cliente),
                MundoDoCupom.unidade(unidade), MundoDoCupom.dinheiro(subtotal), mundo.clienteTemPedidoAnterior(cliente));
        mundo.tentar(() -> {
            mundo.aplicacao.aplicar(codigo, paraCupom, MundoDoCupom.HOJE, mundo.agora());
            mundo.aceito = mundo.cupom(codigo);
        });
    }

    @Dado("a cliente {string} enviou o pedido {string} de {double} na unidade {string} com o cupom {string}")
    public void enviou(String cliente, String pedido, double subtotal, String unidade, String codigo) {
        envia(cliente, pedido, subtotal, unidade, codigo);
        mundo.semRecusa();
    }

    @Quando("a cliente {string} confere o cupom {string} em um pedido de {double} na unidade {string}")
    public void confere(String cliente, String codigo, double subtotal, String unidade) {
        mundo.aceito = null;
        PedidoParaCupom paraCupom = new PedidoParaCupom("", MundoDoCupom.cliente(cliente),
                MundoDoCupom.unidade(unidade), MundoDoCupom.dinheiro(subtotal), mundo.clienteTemPedidoAnterior(cliente));
        mundo.tentar(() -> mundo.aceito = mundo.aplicacao.conferir(codigo, paraCupom, MundoDoCupom.HOJE));
    }

    @Então("o cupom é aceito")
    public void aceito() {
        mundo.semRecusa();
        assertNotNull(mundo.aceito, "esperava o cupom aceito");
    }

    @Então("o cupom é recusado com {string}")
    public void recusado(String motivo) {
        assertEquals(motivo, mundo.mensagemDaRecusa());
        assertNull(mundo.aceito, "não esperava o cupom aceito");
    }

    @Então("o pedido {string} grava um uso do cupom {string}")
    public void gravaUso(String pedido, String codigo) {
        UsoDoCupom uso = mundo.usos.porPedido(pedido)
                .orElseThrow(() -> new AssertionError("esperava um uso do cupom no pedido " + pedido));
        assertEquals(mundo.cupom(codigo).id(), uso.cupomId());
        assertTrue(uso.isAtivo(), "esperava o uso ativo");
    }

    @Então("nenhum uso do cupom é gravado")
    public void nenhumUso() {
        assertTrue(mundo.usos.todos().isEmpty(), "não esperava uso do cupom gravado");
    }

    @Então("nenhum uso do cupom é gravado para o pedido {string}")
    public void nenhumUsoNoPedido(String pedido) {
        assertTrue(mundo.usos.porPedido(pedido).isEmpty(), "não esperava uso do cupom no pedido " + pedido);
    }

    static EstadoDoPedido estadoPeloRotulo(String rotulo) {
        for (EstadoDoPedido estado : EstadoDoPedido.values()) {
            if (estado.rotulo().equals(rotulo)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("estado desconhecido no cenário: " + rotulo);
    }
}
