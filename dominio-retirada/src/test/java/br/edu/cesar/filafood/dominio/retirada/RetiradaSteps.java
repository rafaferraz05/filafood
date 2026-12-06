package br.edu.cesar.filafood.dominio.retirada;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Estado novo por cenário (picocontainer). Todos os efeitos passam pelo domínio de src/main. */
public class RetiradaSteps {

    private static final Map<String, EstadoDaRetirada> ESTADOS = Map.of(
            "aguardando preparo", EstadoDaRetirada.AGUARDANDO_PREPARO,
            "aguardando retirada", EstadoDaRetirada.AGUARDANDO_RETIRADA,
            "entregue", EstadoDaRetirada.ENTREGUE,
            "removido", EstadoDaRetirada.REMOVIDA);

    private final RetiradasEmMemoria repositorio = new RetiradasEmMemoria();
    private final RelogioAjustavel relogio = new RelogioAjustavel(Instant.parse("2026-12-05T12:00:00Z"));
    private final RetiradaServico servico = new RetiradaServico(repositorio, relogio);

    private String erro;

    // ---------- Dado / Quando ----------

    @Dado("o pedido {string} da unidade {string} recebido como {string}")
    public void recebidoDado(String pedido, String unidade, String modalidade) {
        recebido(pedido, unidade, modalidade);
    }

    @Quando("o pedido {string} da unidade {string} é recebido como {string}")
    public void recebido(String pedido, String unidade, String modalidade) {
        tentar(() -> servico.emitirSenha(pedido, unidade, modalidade.equals("retirada")));
    }

    @Dado("que a unidade {string} já emitiu {int} senhas hoje")
    public void jaEmitiu(String unidade, int quantidade) {
        var hoje = LocalDate.now(relogio);
        for (int i = 1; i <= quantidade; i++) {
            repositorio.salvar(Retirada.emitir(RetiradaId.novo(), "antigo-" + i, unidade, new Senha(i), hoje));
        }
    }

    @Quando("o pedido {string} fica pronto")
    public void fica(String pedido) {
        tentar(() -> servico.marcarPronto(pedido));
    }

    @Quando("passam {int} minutos")
    public void passam(int minutos) {
        relogio.avancarMinutos(minutos);
    }

    @Quando("passa um dia")
    public void passaUmDia() {
        relogio.avancarMinutos(24 * 60);
    }

    @Quando("o atendente {string} entrega o produto da unidade {string} com a senha {string}")
    public void entrega(String atendente, String unidade, String senha) {
        tentar(() -> servico.entregar(unidade, senha, atendente));
    }

    @Quando("o atendente {string} remove o produto da unidade {string} com a senha {string}")
    public void remove(String atendente, String unidade, String senha) {
        tentar(() -> servico.remover(unidade, senha, atendente));
    }

    // ---------- Então ----------

    @Então("a operação termina sem recusa")
    public void semRecusa() {
        assertNull(erro, "recusa inesperada: " + erro);
    }

    @Então("a operação é recusada com {string}")
    public void recusada(String mensagem) {
        assertEquals(mensagem, erro);
    }

    @Então("a senha do pedido {string} é {string}")
    public void senha(String pedido, String esperada) {
        assertEquals(esperada, retirada(pedido).getSenha().toString());
    }

    @Então("a unidade {string} já emitiu {int} senhas hoje")
    public void emitidas(String unidade, int esperado) {
        assertEquals(esperado, repositorio.ultimaSenhaDoDia(unidade, LocalDate.now(relogio)));
    }

    @Então("o pedido {string} está {string}")
    public void estado(String pedido, String estado) {
        assertEquals(ESTADOS.get(estado), retirada(pedido).getEstado());
    }

    @Então("a lista de chamada da unidade {string} mostra as senhas {string}")
    public void lista(String unidade, String senhas) {
        var mostradas = servico.listaDeChamada(unidade).stream().map(r -> r.getSenha().toString())
                .collect(java.util.stream.Collectors.joining(", "));
        assertEquals(senhas, mostradas);
    }

    @Então("a lista de chamada da unidade {string} está vazia")
    public void listaVazia(String unidade) {
        assertTrue(servico.listaDeChamada(unidade).isEmpty());
    }

    @Então("a retirada do pedido {string} registra o funcionário {string} e o horário {string}")
    public void registro(String pedido, String funcionario, String horario) {
        var r = retirada(pedido);
        assertEquals(funcionario, r.getFuncionarioId());
        assertEquals(Instant.parse(horario), r.getRetiradoEm() != null ? r.getRetiradoEm() : r.getRemovidaEm());
    }

    @Então("o pedido {string} está sinalizado como não retirado")
    public void sinalizado(String pedido) {
        assertTrue(retirada(pedido).naoRetirado(relogio.instant()));
    }

    @Então("o pedido {string} não está sinalizado como não retirado")
    public void naoSinalizado(String pedido) {
        assertFalse(retirada(pedido).naoRetirado(relogio.instant()));
    }

    @Então("a unidade {string} tem {int} pedidos não retirados")
    public void quantidadeNaoRetirados(String unidade, int esperado) {
        assertEquals(esperado, servico.naoRetirados(unidade).size());
    }

    // ---------- apoio ----------

    private Retirada retirada(String pedido) {
        return repositorio.porPedido(pedido).orElseThrow();
    }

    private void tentar(Runnable acao) {
        erro = null;
        try {
            acao.run();
        } catch (RegraDeNegocioException e) {
            erro = e.getMessage();
        }
    }
}
