package br.edu.cesar.filafood.dominio.cupom.cupom;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;

/**
 * Cupom de desconto da rede (RN 1): código único e não vazio, tipo percentual ou valor fixo, valor,
 * validade, valor mínimo de subtotal, limites de uso e as unidades onde vale. Pode ter desconto
 * máximo e ser restrito ao primeiro pedido do cliente.
 *
 * <p>Desativar não apaga o cupom nem os usos: ele só deixa de ser aceito em novos pedidos, e pode ser
 * reativado a qualquer momento. Dinheiro é {@link BigDecimal} com escala 2.
 */
public class Cupom {

    private static final BigDecimal CEM = new BigDecimal("100");

    private final CupomId id;
    private String codigo;
    private TipoDeCupom tipo;
    private BigDecimal valor;
    private LocalDate inicio;
    private LocalDate fim;
    private BigDecimal valorMinimo;
    private int limiteTotal;
    private int limitePorCliente;
    private Set<String> unidades;
    private BigDecimal descontoMaximo;
    private boolean somentePrimeiroPedido;
    private boolean ativo = true;

    public Cupom(CupomId id, DadosDoCupom dados) {
        if (id == null) {
            throw new IllegalArgumentException("o id do cupom é obrigatório");
        }
        this.id = id;
        alterar(dados);
    }

    /** Reconstitui o cupom a partir da persistência, preservando o estado. */
    public static Cupom reconstituir(CupomId id, DadosDoCupom dados, boolean ativo) {
        Cupom cupom = new Cupom(id, dados);
        cupom.ativo = ativo;
        return cupom;
    }

    /** Código como a rede o guarda: sem espaços nas pontas e em maiúsculas. */
    public static String normalizarCodigo(String codigo) {
        return codigo == null ? "" : codigo.strip().toUpperCase(Locale.ROOT);
    }

    /** Edição do cadastro: valida todos os campos antes de alterar qualquer um. */
    public final void alterar(DadosDoCupom dados) {
        if (dados == null) {
            throw new IllegalArgumentException("os dados do cupom são obrigatórios");
        }
        String codigoNormalizado = normalizarCodigo(dados.codigo());
        if (codigoNormalizado.isEmpty()) {
            throw new RegraDeNegocioException("informe o código do cupom");
        }
        if (codigoNormalizado.length() > 30) {
            throw new RegraDeNegocioException("o código do cupom deve ter até 30 caracteres");
        }
        if (!codigoNormalizado.matches("[A-Z0-9_-]+")) {
            throw new RegraDeNegocioException("o código do cupom deve ter só letras, números, hífen ou sublinhado");
        }
        if (dados.tipo() == null) {
            throw new RegraDeNegocioException("informe o tipo do cupom");
        }
        if (dados.valor() == null || dados.valor().signum() <= 0) {
            throw new RegraDeNegocioException("o valor do cupom deve ser maior que zero");
        }
        if (dados.tipo() == TipoDeCupom.PERCENTUAL
                && (dados.valor().compareTo(BigDecimal.ONE) < 0 || dados.valor().compareTo(CEM) > 0)) {
            throw new RegraDeNegocioException("o percentual deve estar entre 1 e 100");
        }
        if (dados.descontoMaximo() != null && dados.descontoMaximo().signum() <= 0) {
            throw new RegraDeNegocioException("o desconto máximo deve ser maior que zero");
        }
        if (dados.inicio() == null || dados.fim() == null) {
            throw new RegraDeNegocioException("informe a validade do cupom");
        }
        if (dados.fim().isBefore(dados.inicio())) {
            throw new RegraDeNegocioException("o fim da validade não pode ser anterior ao início");
        }
        if (dados.valorMinimo() == null || dados.valorMinimo().signum() < 0) {
            throw new RegraDeNegocioException("o valor mínimo do subtotal não pode ser negativo");
        }
        if (dados.limiteTotal() <= 0) {
            throw new RegraDeNegocioException("o limite total de usos deve ser maior que zero");
        }
        if (dados.limitePorCliente() <= 0) {
            throw new RegraDeNegocioException("o limite de usos por cliente deve ser maior que zero");
        }
        if (dados.unidades().isEmpty() || dados.unidades().stream().anyMatch(u -> u == null || u.isBlank())) {
            throw new RegraDeNegocioException("informe ao menos uma unidade do cupom");
        }
        this.codigo = codigoNormalizado;
        this.tipo = dados.tipo();
        this.valor = dados.valor().setScale(2, java.math.RoundingMode.HALF_UP);
        this.inicio = dados.inicio();
        this.fim = dados.fim();
        this.valorMinimo = dados.valorMinimo().setScale(2, java.math.RoundingMode.HALF_UP);
        this.limiteTotal = dados.limiteTotal();
        this.limitePorCliente = dados.limitePorCliente();
        this.unidades = Set.copyOf(dados.unidades());
        this.descontoMaximo = dados.descontoMaximo() == null ? null
                : dados.descontoMaximo().setScale(2, java.math.RoundingMode.HALF_UP);
        this.somentePrimeiroPedido = dados.somentePrimeiroPedido();
    }

    public void desativar() {
        if (!ativo) {
            throw new RegraDeNegocioException("o cupom já está desativado");
        }
        ativo = false;
    }

    public void reativar() {
        if (ativo) {
            throw new RegraDeNegocioException("o cupom já está ativo");
        }
        ativo = true;
    }

    /** A validade é inclusiva nas duas pontas. */
    public boolean vigenteEm(LocalDate data) {
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }

    public boolean valeNaUnidade(String unidadeId) {
        return unidadeId != null && unidades.contains(unidadeId);
    }

    /** Situação na lista: desativado vence; ativo cuja validade já terminou aparece como expirado. */
    public SituacaoDoCupom situacaoEm(LocalDate data) {
        if (!ativo) {
            return SituacaoDoCupom.DESATIVADO;
        }
        return data.isAfter(fim) ? SituacaoDoCupom.EXPIRADO : SituacaoDoCupom.ATIVO;
    }

    public DadosDoCupom dados() {
        return new DadosDoCupom(codigo, tipo, valor, inicio, fim, valorMinimo, limiteTotal, limitePorCliente,
                unidades, descontoMaximo, somentePrimeiroPedido);
    }

    public CupomId id() {
        return id;
    }

    public String codigo() {
        return codigo;
    }

    public TipoDeCupom tipo() {
        return tipo;
    }

    public BigDecimal valor() {
        return valor;
    }

    public LocalDate inicio() {
        return inicio;
    }

    public LocalDate fim() {
        return fim;
    }

    public BigDecimal valorMinimo() {
        return valorMinimo;
    }

    public int limiteTotal() {
        return limiteTotal;
    }

    public int limitePorCliente() {
        return limitePorCliente;
    }

    public Set<String> unidades() {
        return unidades;
    }

    public Optional<BigDecimal> descontoMaximo() {
        return Optional.ofNullable(descontoMaximo);
    }

    public boolean somentePrimeiroPedido() {
        return somentePrimeiroPedido;
    }

    public boolean isAtivo() {
        return ativo;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof Cupom cupom && id.equals(cupom.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
