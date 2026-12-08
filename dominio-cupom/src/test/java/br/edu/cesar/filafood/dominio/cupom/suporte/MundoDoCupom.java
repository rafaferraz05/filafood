package br.edu.cesar.filafood.dominio.cupom.suporte;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomServico;
import br.edu.cesar.filafood.dominio.cupom.cupom.DadosDoCupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.TipoDeCupom;
import br.edu.cesar.filafood.dominio.cupom.pedido.CicloDoPedido;
import br.edu.cesar.filafood.dominio.cupom.pedido.DesfechoDoCancelamento;
import br.edu.cesar.filafood.dominio.cupom.pedido.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.cupom.pedido.PedidoMontado;
import br.edu.cesar.filafood.dominio.cupom.pedido.ProdutoParaVenda;
import br.edu.cesar.filafood.dominio.cupom.total.TaxaEstimada;
import br.edu.cesar.filafood.dominio.cupom.total.TotalDoPedido;
import br.edu.cesar.filafood.dominio.cupom.uso.AplicacaoDoCupom;

/**
 * Estado compartilhado pelos passos de um cenário da F10, injetado pelo construtor das classes de
 * passos. Só guarda entradas e dublês: as regras vêm do {@code src/main}.
 */
public class MundoDoCupom {

    /** Hoje, nos cenários: os pedidos dos protótipos são de 20/10/2026, no horário de Recife. */
    public static final LocalDate HOJE = LocalDate.of(2026, 10, 20);
    public static final ZoneOffset FUSO = ZoneOffset.ofHours(-3);

    private static final Map<String, String> UNIDADES = Map.of(
            "Boa Viagem", "00000000-0000-0000-0000-000000000001",
            "Centro", "00000000-0000-0000-0000-000000000002",
            "Pina", "00000000-0000-0000-0000-000000000003");

    public final CuponsEmMemoria cupons = new CuponsEmMemoria();
    public final UsosEmMemoria usos = new UsosEmMemoria();
    public final CupomServico servicoDeCupons = new CupomServico(cupons);
    public final AplicacaoDoCupom aplicacao = new AplicacaoDoCupom(cupons, usos);

    /** Cardápio da unidade por nome do produto. */
    public final Map<String, ProdutoParaVenda> cardapio = new LinkedHashMap<>();
    /** Pedidos anteriores de cada cliente, pelo estado. */
    public final Map<String, Map<String, EstadoDoPedido>> pedidosAnteriores = new HashMap<>();

    public PedidoMontado montado;
    public CicloDoPedido ciclo;
    public String pedidoId;
    public String cliente;
    public Cupom aceito;
    public TaxaEstimada taxa = valor -> BigDecimal.ZERO;
    public TotalDoPedido total;
    public DesfechoDoCancelamento desfecho;
    public RegraDeNegocioException recusa;

    private LocalDate data = HOJE;
    private Instant relogio = HOJE.atTime(19, 0).toInstant(FUSO);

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

    /** Cliente por nome, com uma identidade estável no cenário. */
    public static String cliente(String nome) {
        return "cliente-" + nome.toLowerCase();
    }

    public Cupom cupom(String codigo) {
        return cupons.porCodigo(Cupom.normalizarCodigo(codigo))
                .orElseThrow(() -> new AssertionError("cupom não cadastrado no cenário: " + codigo));
    }

    /** Cupom de valor fixo padrão dos cenários de cadastro, como o FILA10 do protótipo. */
    public static DadosDoCupom cupomPadrao(String codigo) {
        return new DadosDoCupom(codigo, TipoDeCupom.VALOR_FIXO, new BigDecimal("10.00"), LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 31), new BigDecimal("39.00"), 200, 1, Set.of(unidade("Boa Viagem")), null,
                false);
    }

    public static BigDecimal dinheiro(String texto) {
        return new BigDecimal(texto.strip().replace(".", "").replace(',', '.'));
    }

    public static BigDecimal dinheiro(double valor) {
        return BigDecimal.valueOf(valor);
    }

    public boolean clienteTemPedidoAnterior(String nome) {
        return pedidosAnteriores.getOrDefault(cliente(nome), Map.of()).values().stream()
                .anyMatch(estado -> estado != EstadoDoPedido.RECUSADO && estado != EstadoDoPedido.CANCELADO);
    }

    public static String novoPedido() {
        return "pedido-" + UUID.randomUUID();
    }

    /** Fixa o dia e a hora do próximo evento do cenário. */
    public Instant em(LocalDate dia, String hora) {
        data = dia;
        relogio = dia.atTime(LocalTime.parse(hora)).toInstant(FUSO);
        return relogio;
    }

    /** Hora do próximo evento no mesmo dia do último. */
    public Instant as(String hora) {
        return em(data, hora);
    }

    /** Relógio que anda um minuto a cada evento, para cenários sem hora explícita. */
    public Instant agora() {
        relogio = relogio.plusSeconds(60);
        return relogio;
    }

    public static String horaLocal(Instant instante) {
        return instante.atOffset(FUSO).toLocalTime().toString();
    }
}
