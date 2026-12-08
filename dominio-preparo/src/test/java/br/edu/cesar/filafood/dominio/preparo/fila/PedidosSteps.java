package br.edu.cesar.filafood.dominio.preparo.fila;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.edu.cesar.filafood.dominio.preparo.suporte.MundoDaCozinha;
import io.cucumber.java.pt.Dado;

/** Passos que põem pedidos na cozinha, com prazo e estado já conhecidos, para as RN 1, 3, 4, 5 e 6. */
public class PedidosSteps {

    private final MundoDaCozinha mundo;

    public PedidosSteps(MundoDaCozinha mundo) {
        this.mundo = mundo;
    }

    @Dado("os pedidos da unidade {string}:")
    public void pedidosDaUnidade(String nomeDaUnidade, List<Map<String, String>> linhas) {
        String unidade = MundoDaCozinha.unidade(nomeDaUnidade);
        for (Map<String, String> linha : linhas) {
            EstadoNaCozinha estado = estado(linha.get("estado").strip());
            Instant chegada = MundoDaCozinha.as(linha.get("chegada").strip());
            String destino = linha.get("destino");
            mundo.pedidos.salvar(PedidoNaCozinha.reconstituir(linha.get("pedido").strip(), unidade,
                    destino == null || destino.strip().equals("entrega") ? Destino.ENTREGA : Destino.RETIRADA,
                    chegada, MundoDaCozinha.as(linha.get("prazo").strip()), mundo.itens(linha.get("itens")), estado,
                    estado == EstadoNaCozinha.EM_PREPARO ? chegada.plusSeconds(60) : null, null, ""));
        }
    }

    @Dado("o pedido {string} enviado com {int} {string}")
    public void enviadoCom(String pedido, int quantidade, String produto) {
        salvar(pedido, EstadoNaCozinha.ENVIADO, List.of(mundo.item(produto, quantidade)));
    }

    @Dado("o pedido {string} em preparo com {int} {string} pendentes")
    public void emPreparoPendentes(String pedido, int quantidade, String produto) {
        salvar(pedido, EstadoNaCozinha.EM_PREPARO, List.of(mundo.item(produto, quantidade)));
    }

    @Dado("o pedido {string} em preparo com {int} {string} pronto e {int} {string} pendente")
    public void emPreparoComPronto(String pedido, int prontos, String produtoPronto, int pendentes,
            String produtoPendente) {
        ItemDePreparo pronto = mundo.item(produtoPronto, prontos);
        List<ItemDePreparo> itens = new ArrayList<>();
        itens.add(ItemDePreparo.reconstituir(pronto.id(), pronto.produtoId(), pronto.nome(), pronto.quantidade(),
                pronto.estacaoId(), pronto.nomeDaEstacao(), pronto.tempoUnitarioMinutos(), MundoDaCozinha.as("19:00")));
        itens.add(mundo.item(produtoPendente, pendentes));
        salvar(pedido, EstadoNaCozinha.EM_PREPARO, itens);
    }

    @Dado("o pedido {string} concluído com {int} {string}")
    public void concluidoCom(String pedido, int quantidade, String produto) {
        ItemDePreparo item = mundo.item(produto, quantidade);
        ItemDePreparo pronto = ItemDePreparo.reconstituir(item.id(), item.produtoId(), item.nome(), item.quantidade(),
                item.estacaoId(), item.nomeDaEstacao(), item.tempoUnitarioMinutos(), MundoDaCozinha.as("18:51"));
        mundo.pedidos.salvar(PedidoNaCozinha.reconstituir(pedido, mundo.unidade, Destino.ENTREGA,
                MundoDaCozinha.as("18:30"), MundoDaCozinha.as("18:42"), List.of(pronto), EstadoNaCozinha.CONCLUIDO,
                MundoDaCozinha.as("18:31"), MundoDaCozinha.as("18:51"), ""));
    }

    private void salvar(String pedido, EstadoNaCozinha estado, List<ItemDePreparo> itens) {
        Instant chegada = MundoDaCozinha.as("19:00");
        mundo.pedidos.salvar(PedidoNaCozinha.reconstituir(pedido, mundo.unidade, Destino.ENTREGA, chegada,
                chegada.plusSeconds(1800), itens, estado,
                estado == EstadoNaCozinha.EM_PREPARO ? chegada.plusSeconds(60) : null, null, ""));
    }

    static EstadoNaCozinha estado(String rotulo) {
        for (EstadoNaCozinha estado : EstadoNaCozinha.values()) {
            if (estado.rotulo().equals(rotulo)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("estado desconhecido no cenário: " + rotulo);
    }
}
