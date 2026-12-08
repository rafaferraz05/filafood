package br.edu.cesar.filafood.dominio.preparo.suporte;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.preparo.atraso.VigilanciaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoServico;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoServico;
import br.edu.cesar.filafood.dominio.preparo.fila.ItemDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.prazo.RecebimentoNaCozinha;

/**
 * Estado compartilhado pelos passos de um cenário da F11. Só guarda entradas e dublês: as regras vêm
 * do {@code src/main}. Os horários são de 20/10/2026, no fuso de Recife, como nos protótipos.
 */
public class MundoDaCozinha {

    public static final LocalDate HOJE = LocalDate.of(2026, 10, 20);
    public static final ZoneOffset FUSO = ZoneOffset.ofHours(-3);

    private static final Map<String, String> UNIDADES = Map.of(
            "Boa Viagem", "00000000-0000-0000-0000-000000000001",
            "Centro", "00000000-0000-0000-0000-000000000002");

    public final CozinhaEmMemoria.Estacoes estacoes = new CozinhaEmMemoria.Estacoes();
    public final CozinhaEmMemoria.Configuracoes configuracoes = new CozinhaEmMemoria.Configuracoes();
    public final CozinhaEmMemoria.Pedidos pedidos = new CozinhaEmMemoria.Pedidos();
    public final CozinhaEmMemoria.Alertas alertas = new CozinhaEmMemoria.Alertas();
    public final EstacaoServico servicoDeEstacoes = new EstacaoServico(estacoes, pedidos);
    public final ConfiguracaoServico servicoDeConfiguracao = new ConfiguracaoServico(configuracoes, estacoes);
    public final RecebimentoNaCozinha recebimento = new RecebimentoNaCozinha(configuracoes, estacoes, pedidos);
    public final VigilanciaDeAtraso vigilancia = new VigilanciaDeAtraso(alertas);

    public String unidade = unidade("Boa Viagem");
    public RegraDeNegocioException recusa;
    public final List<String> baixasAcionadas = new ArrayList<>();

    public void tentar(Runnable acao) {
        try {
            acao.run();
            recusa = null;
        } catch (RegraDeNegocioException e) {
            recusa = e;
        }
    }

    public void semRecusa() {
        if (recusa != null) {
            fail("não esperava recusa, mas veio: " + recusa.getMessage());
        }
    }

    public String mensagemDaRecusa() {
        assertNotNull(recusa, "esperava uma recusa");
        return recusa.getMessage();
    }

    public static String unidade(String nome) {
        String id = UNIDADES.get(nome);
        if (id == null) {
            throw new IllegalArgumentException("unidade desconhecida nos cenários: " + nome);
        }
        return id;
    }

    public static Instant as(String hora) {
        return HOJE.atTime(LocalTime.parse(hora)).toInstant(FUSO);
    }

    public static String hora(Instant instante) {
        return instante.atOffset(FUSO).toLocalTime().toString();
    }

    public static String produto(String nome) {
        return "produto-" + nome.toLowerCase().replace(' ', '-');
    }

    public EstacaoDePreparo estacao(String nome) {
        return estacao(unidade, nome);
    }

    public EstacaoDePreparo estacao(String unidadeId, String nome) {
        return estacoes.porNome(unidadeId, nome)
                .orElseThrow(() -> new AssertionError("estação não cadastrada no cenário: " + nome));
    }

    public PedidoNaCozinha pedido(String pedidoId) {
        return pedidos.porId(pedidoId)
                .orElseThrow(() -> new AssertionError("pedido não está na cozinha no cenário: " + pedidoId));
    }

    /** Item de preparo com a estação e o tempo da configuração do produto, como na chegada do pedido. */
    public ItemDePreparo item(String nome, int quantidade) {
        ConfiguracaoDePreparo configuracao = configuracoes.doProduto(unidade, produto(nome))
                .orElseThrow(() -> new AssertionError("produto sem configuração no cenário: " + nome));
        EstacaoDePreparo estacao = estacoes.porId(configuracao.estacaoId()).orElseThrow();
        return new ItemDePreparo(UUID.randomUUID(), produto(nome), nome, quantidade, estacao.id(), estacao.nome(),
                configuracao.tempoUnitarioMinutos());
    }

    /** Itens no formato dos cenários: "2 Duplo, 1 Batata Frita". */
    public List<ItemDePreparo> itens(String texto) {
        List<ItemDePreparo> itens = new ArrayList<>();
        for (String parte : texto.split(",")) {
            String linha = parte.strip();
            int espaco = linha.indexOf(' ');
            itens.add(item(linha.substring(espaco + 1).strip(), Integer.parseInt(linha.substring(0, espaco))));
        }
        return itens;
    }
}
