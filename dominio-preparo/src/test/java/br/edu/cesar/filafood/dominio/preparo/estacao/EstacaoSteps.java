package br.edu.cesar.filafood.dominio.preparo.estacao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import br.edu.cesar.filafood.dominio.preparo.suporte.MundoDaCozinha;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos do cadastro de estação de preparo (F11 RN 1) e da tabela de estações dos cenários. */
public class EstacaoSteps {

    private final MundoDaCozinha mundo;

    public EstacaoSteps(MundoDaCozinha mundo) {
        this.mundo = mundo;
    }

    @Dado("as estações da unidade {string}:")
    public void estacoesDaUnidade(String nomeDaUnidade, List<Map<String, String>> linhas) {
        String unidade = MundoDaCozinha.unidade(nomeDaUnidade);
        mundo.unidade = unidade;
        for (Map<String, String> linha : linhas) {
            mundo.estacoes.salvar(EstacaoDePreparo.reconstituir(EstacaoId.novo(), unidade, linha.get("estação").strip(),
                    Integer.parseInt(linha.get("capacidade").strip()), "ativa".equals(linha.get("estado").strip())));
        }
    }

    @Quando("o gestor cadastra a estação {string} com capacidade {int} na unidade {string}")
    public void cadastrar(String nome, int capacidade, String unidade) {
        mundo.tentar(() -> mundo.servicoDeEstacoes.cadastrar(MundoDaCozinha.unidade(unidade), nome, capacidade));
    }

    @Quando("o gestor muda a capacidade da {string} para {int}")
    public void mudarCapacidade(String nome, int capacidade) {
        EstacaoDePreparo estacao = mundo.estacao(nome);
        mundo.tentar(() -> mundo.servicoDeEstacoes.editar(estacao.id(), estacao.nome(), capacidade));
        mundo.semRecusa();
    }

    @Quando("o gestor desativa a estação {string}")
    public void desativar(String nome) {
        mundo.tentar(() -> mundo.servicoDeEstacoes.desativar(mundo.estacao(nome).id()));
    }

    @Quando("o gestor reativa a estação {string}")
    public void reativar(String nome) {
        mundo.tentar(() -> mundo.servicoDeEstacoes.reativar(mundo.estacao(nome).id()));
    }

    @Então("a estação {string} fica {string}")
    public void fica(String nome, String estado) {
        assertEquals(estado, mundo.estacao(nome).isAtiva() ? "ativa" : "inativa");
    }

    @Então("a estação {string} da unidade {string} fica {string}")
    public void ficaNaUnidade(String nome, String unidade, String estado) {
        mundo.semRecusa();
        assertEquals(estado, mundo.estacao(MundoDaCozinha.unidade(unidade), nome).isAtiva() ? "ativa" : "inativa");
    }

    @Então("a estação {string} tem capacidade {int}")
    public void temCapacidade(String nome, int capacidade) {
        mundo.semRecusa();
        assertEquals(capacidade, mundo.estacao(nome).capacidade());
    }

    @Então("o cadastro é recusado com {string}")
    public void cadastroRecusado(String mensagem) {
        assertEquals(mensagem, mundo.mensagemDaRecusa());
    }

    @Então("a unidade {string} continua com {int} estações")
    public void continuaCom(String unidade, int quantidade) {
        assertEquals(quantidade, mundo.estacoes.daUnidade(MundoDaCozinha.unidade(unidade)).size());
    }
}
