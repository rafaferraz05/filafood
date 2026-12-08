package br.edu.cesar.filafood.dominio.cupom.cupom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import br.edu.cesar.filafood.dominio.cupom.suporte.MundoDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupom;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

/** Passos do cadastro de cupom (F10 RN 1) e da tabela de cupons da rede usada nas outras regras. */
public class CupomSteps {

    private final MundoDoCupom mundo;

    public CupomSteps(MundoDoCupom mundo) {
        this.mundo = mundo;
    }

    @Quando("o gestor cadastra o cupom {string} de valor fixo {double}, válido de {string} a {string}, com valor mínimo {double}, limite total {int} e limite por cliente {int}, na unidade {string}")
    public void cadastrarValorFixo(String codigo, double valor, String inicio, String fim, double minimo,
            int limiteTotal, int limitePorCliente, String unidade) {
        mundo.tentar(() -> mundo.servicoDeCupons.cadastrar(new DadosDoCupom(codigo, TipoDeCupom.VALOR_FIXO,
                MundoDoCupom.dinheiro(valor), LocalDate.parse(inicio), LocalDate.parse(fim),
                MundoDoCupom.dinheiro(minimo), limiteTotal, limitePorCliente, Set.of(MundoDoCupom.unidade(unidade)),
                null, false)));
        mundo.semRecusa();
    }

    @Quando("o gestor cadastra o cupom {string} percentual de {double} com desconto máximo {double}, válido de {string} a {string}, com valor mínimo {double}, limite total {int} e limite por cliente {int}, nas unidades {string} e {string}, só no primeiro pedido")
    public void cadastrarPercentual(String codigo, double percentual, double maximo, String inicio, String fim,
            double minimo, int limiteTotal, int limitePorCliente, String unidade, String outraUnidade) {
        mundo.tentar(() -> mundo.servicoDeCupons.cadastrar(new DadosDoCupom(codigo, TipoDeCupom.PERCENTUAL,
                MundoDoCupom.dinheiro(percentual), LocalDate.parse(inicio), LocalDate.parse(fim),
                MundoDoCupom.dinheiro(minimo), limiteTotal, limitePorCliente,
                Set.of(MundoDoCupom.unidade(unidade), MundoDoCupom.unidade(outraUnidade)),
                MundoDoCupom.dinheiro(maximo), true)));
        mundo.semRecusa();
    }

    @Dado("o cupom {string} cadastrado")
    public void cupomCadastrado(String codigo) {
        mundo.servicoDeCupons.cadastrar(MundoDoCupom.cupomPadrao(codigo));
    }

    @Dado("os cupons {string} e {string} cadastrados")
    public void cuponsCadastrados(String um, String outro) {
        cupomCadastrado(um);
        cupomCadastrado(outro);
    }

    @Dado("o cupom {string} cadastrado com {int} usos")
    public void cupomComUsos(String codigo, int usos) {
        Cupom cupom = mundo.servicoDeCupons.cadastrar(MundoDoCupom.cupomPadrao(codigo));
        for (int i = 0; i < usos; i++) {
            mundo.usos.salvar(new UsoDoCupom(UUID.randomUUID(), cupom.id(), MundoDoCupom.novoPedido(),
                    "cliente-" + i, mundo.agora()));
        }
    }

    @Dado("o cupom {string} desativado")
    public void cupomDesativado(String codigo) {
        Cupom cupom = mundo.servicoDeCupons.cadastrar(MundoDoCupom.cupomPadrao(codigo));
        mundo.servicoDeCupons.desativar(cupom.id());
    }

    @Dado("o cupom {string} cadastrado com validade de {string} a {string}")
    public void cupomComValidade(String codigo, String inicio, String fim) {
        DadosDoCupom padrao = MundoDoCupom.cupomPadrao(codigo);
        mundo.servicoDeCupons.cadastrar(new DadosDoCupom(codigo, padrao.tipo(), padrao.valor(), LocalDate.parse(inicio),
                LocalDate.parse(fim), padrao.valorMinimo(), padrao.limiteTotal(), padrao.limitePorCliente(),
                padrao.unidades(), padrao.descontoMaximo(), padrao.somentePrimeiroPedido()));
    }

    /** Cupons dos protótipos, com o estado do cadastro. */
    @Dado("os cupons da rede:")
    public void cuponsDaRede(List<Map<String, String>> linhas) {
        for (Map<String, String> linha : linhas) {
            Set<String> unidades = Arrays.stream(texto(linha, "unidades").split(","))
                    .map(String::strip).filter(nome -> !nome.isEmpty()).map(MundoDoCupom::unidade)
                    .collect(Collectors.toSet());
            String maximo = texto(linha, "desconto máximo");
            DadosDoCupom dados = new DadosDoCupom(texto(linha, "código"),
                    texto(linha, "tipo").equals("percentual") ? TipoDeCupom.PERCENTUAL : TipoDeCupom.VALOR_FIXO,
                    MundoDoCupom.dinheiro(texto(linha, "valor")), LocalDate.parse(texto(linha, "válido de")),
                    LocalDate.parse(texto(linha, "válido até")), MundoDoCupom.dinheiro(texto(linha, "valor mínimo")),
                    Integer.parseInt(texto(linha, "limite total")), Integer.parseInt(texto(linha, "por cliente")),
                    unidades, maximo.isEmpty() ? null : MundoDoCupom.dinheiro(maximo),
                    texto(linha, "primeiro pedido").equals("sim"));
            mundo.cupons.salvar(Cupom.reconstituir(CupomId.novo(), dados, texto(linha, "estado").equals("ativo")));
        }
    }

    @Quando("o gestor cadastra outro cupom com o código {string}")
    public void cadastrarOutro(String codigo) {
        mundo.tentar(() -> mundo.servicoDeCupons.cadastrar(MundoDoCupom.cupomPadrao(codigo)));
    }

    @Quando("o gestor cadastra um cupom em que {string} é {string}")
    public void cadastrarComCampo(String campo, String valor) {
        DadosDoCupom base = MundoDoCupom.cupomPadrao("NOVO10");
        String codigo = base.codigo();
        TipoDeCupom tipo = base.tipo();
        BigDecimal valorDoCupom = base.valor();
        LocalDate fim = base.fim();
        BigDecimal minimo = base.valorMinimo();
        int limiteTotal = base.limiteTotal();
        int limitePorCliente = base.limitePorCliente();
        Set<String> unidades = new HashSet<>(base.unidades());
        BigDecimal maximo = base.descontoMaximo();
        switch (campo) {
            case "código" -> codigo = valor;
            case "valor fixo" -> valorDoCupom = MundoDoCupom.dinheiro(valor);
            case "percentual" -> {
                tipo = TipoDeCupom.PERCENTUAL;
                valorDoCupom = MundoDoCupom.dinheiro(valor);
            }
            case "desconto máximo" -> maximo = MundoDoCupom.dinheiro(valor);
            case "fim da validade" -> fim = LocalDate.parse(valor);
            case "valor mínimo" -> minimo = MundoDoCupom.dinheiro(valor);
            case "limite total" -> limiteTotal = Integer.parseInt(valor);
            case "limite por cliente" -> limitePorCliente = Integer.parseInt(valor);
            case "unidades" -> unidades.clear();
            default -> throw new IllegalArgumentException("campo desconhecido no cenário: " + campo);
        }
        DadosDoCupom dados = new DadosDoCupom(codigo, tipo, valorDoCupom, base.inicio(), fim, minimo, limiteTotal,
                limitePorCliente, unidades, maximo, base.somentePrimeiroPedido());
        mundo.tentar(() -> mundo.servicoDeCupons.cadastrar(dados));
    }

    @Quando("o gestor muda o código do cupom {string} para {string}")
    public void mudarCodigo(String codigo, String novo) {
        Cupom cupom = mundo.cupom(codigo);
        DadosDoCupom atual = cupom.dados();
        mundo.tentar(() -> mundo.servicoDeCupons.editar(cupom.id(), new DadosDoCupom(novo, atual.tipo(),
                atual.valor(), atual.inicio(), atual.fim(), atual.valorMinimo(), atual.limiteTotal(),
                atual.limitePorCliente(), atual.unidades(), atual.descontoMaximo(), atual.somentePrimeiroPedido())));
    }

    @Quando("o gestor muda o valor mínimo do cupom {string} para {double}")
    public void mudarValorMinimo(String codigo, double minimo) {
        Cupom cupom = mundo.cupom(codigo);
        DadosDoCupom atual = cupom.dados();
        mundo.tentar(() -> mundo.servicoDeCupons.editar(cupom.id(), new DadosDoCupom(atual.codigo(), atual.tipo(),
                atual.valor(), atual.inicio(), atual.fim(), MundoDoCupom.dinheiro(minimo), atual.limiteTotal(),
                atual.limitePorCliente(), atual.unidades(), atual.descontoMaximo(), atual.somentePrimeiroPedido())));
        mundo.semRecusa();
    }

    @Quando("o gestor desativa o cupom {string}")
    public void desativar(String codigo) {
        mundo.tentar(() -> mundo.servicoDeCupons.desativar(mundo.cupom(codigo).id()));
    }

    @Quando("o gestor reativa o cupom {string}")
    public void reativar(String codigo) {
        mundo.tentar(() -> mundo.servicoDeCupons.reativar(mundo.cupom(codigo).id()));
    }

    @Então("o cupom {string} fica {string}")
    public void ficaNaSituacao(String codigo, String situacao) {
        assertEquals(situacao, mundo.cupom(codigo).situacaoEm(MundoDoCupom.HOJE).rotulo());
    }

    @Então("o cupom {string} vale só no primeiro pedido do cliente")
    public void valeSoNoPrimeiroPedido(String codigo) {
        assertTrue(mundo.cupom(codigo).somentePrimeiroPedido(), "esperava o cupom restrito ao primeiro pedido");
    }

    @Então("o cadastro é recusado com {string}")
    public void cadastroRecusado(String mensagem) {
        assertEquals(mensagem, mundo.mensagemDaRecusa());
    }

    @Então("a rede tem {int} cupom")
    public void redeTem(int quantidade) {
        assertEquals(quantidade, mundo.cupons.todos().size());
    }

    @Então("o cupom {string} continua com o código {string}")
    public void continuaComCodigo(String codigo, String esperado) {
        assertEquals(esperado, mundo.cupom(codigo).codigo());
    }

    @Então("o cupom {string} tem valor mínimo {double}")
    public void temValorMinimo(String codigo, double minimo) {
        assertEquals(0, MundoDoCupom.dinheiro(minimo).compareTo(mundo.cupom(codigo).valorMinimo()));
    }

    @Então("o cupom {string} continua com {int} usos")
    public void continuaComUsos(String codigo, int usos) {
        temUsos(codigo, usos);
    }

    @Então("o cupom {string} tem {int} uso(s)")
    public void temUsos(String codigo, int usos) {
        assertEquals(usos, mundo.usos.ativosDoCupom(mundo.cupom(codigo).id()));
    }

    private static String texto(Map<String, String> linha, String coluna) {
        String valor = linha.get(coluna);
        return valor == null ? "" : valor.strip();
    }
}
