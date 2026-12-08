package br.edu.cesar.filafood.dominio.preparo.configuracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import br.edu.cesar.filafood.dominio.preparo.suporte.MundoDaCozinha;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos da configuração de preparo do produto (F11 RN 2) e da tabela de configuração dos cenários. */
public class ConfiguracaoSteps {

    private final MundoDaCozinha mundo;

    public ConfiguracaoSteps(MundoDaCozinha mundo) {
        this.mundo = mundo;
    }

    /** A tabela grava direto pela porta: estação inativa pode já ter produtos de antes da desativação. */
    @Dado("a configuração de preparo da unidade {string}:")
    public void configuracaoDaUnidade(String nomeDaUnidade, List<Map<String, String>> linhas) {
        String unidade = MundoDaCozinha.unidade(nomeDaUnidade);
        for (Map<String, String> linha : linhas) {
            mundo.configuracoes.salvar(new ConfiguracaoDePreparo(unidade, MundoDaCozinha.produto(linha.get("produto").strip()),
                    mundo.estacao(unidade, linha.get("estação").strip()).id(),
                    Integer.parseInt(linha.get("tempo").strip())));
        }
    }

    @Quando("o gestor define o preparo do/da {string} na/no {string} com {int} minutos")
    public void definir(String produto, String estacao, int minutos) {
        mundo.tentar(() -> mundo.servicoDeConfiguracao.definir(mundo.unidade, MundoDaCozinha.produto(produto),
                mundo.estacao(estacao).id(), minutos));
    }

    @Então("o/a {string} é preparado/preparada na/no {string} em {int} minutos")
    public void preparadoEm(String produto, String estacao, int minutos) {
        ConfiguracaoDePreparo configuracao = mundo.configuracoes.doProduto(mundo.unidade, MundoDaCozinha.produto(produto))
                .orElseThrow(() -> new AssertionError("produto sem configuração: " + produto));
        assertEquals(mundo.estacao(estacao).id(), configuracao.estacaoId());
        assertEquals(minutos, configuracao.tempoUnitarioMinutos());
    }

    @Então("a {string} tem uma única configuração de preparo na unidade")
    public void unicaConfiguracao(String produto) {
        assertEquals(1, mundo.configuracoes.daUnidade(mundo.unidade).stream()
                .filter(c -> c.produtoId().equals(MundoDaCozinha.produto(produto))).count());
    }

    @Então("a {string} continua sem configuração de preparo")
    public void semConfiguracao(String produto) {
        assertTrue(mundo.configuracoes.doProduto(mundo.unidade, MundoDaCozinha.produto(produto)).isEmpty());
    }

    @Então("a configuração é recusada com {string}")
    public void recusada(String mensagem) {
        assertEquals(mensagem, mundo.mensagemDaRecusa());
    }
}
