package br.edu.cesar.filafood.dominio.fidelidade;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Raiz da conta: coordena saldo, extrato e resgates em uma única seção crítica.
 * A proteção vale para esta instância. Entre processos, o adaptador de persistência
 * deve usar transação, versão/lock e restrições de unicidade.
 */
public final class ContaDeFidelidade {
    private final String clienteId;
    private long saldo;
    private final Map<String, BigDecimal> entregasCreditadas = new LinkedHashMap<>();
    private final Map<String, Resgate> resgates = new LinkedHashMap<>();
    // Mantido após a liberação: replay de um pedido antigo não pode criar novo vínculo.
    private final Map<String, String> historicoDeVinculos = new LinkedHashMap<>();
    private final List<MovimentacaoDePontos> extrato = new ArrayList<>();

    public ContaDeFidelidade(String clienteId) {
        this.clienteId = Validacao.texto(clienteId, "informe o cliente da conta");
    }

    public synchronized EstadoPersistidoDaConta estadoPersistido() {
        return new EstadoPersistidoDaConta(clienteId, saldo, entregasCreditadas, resgates, historicoDeVinculos, extrato);
    }

    /** Restaura sem creditar, debitar ou cancelar novamente; rejeita fotografias inconsistentes. */
    public static ContaDeFidelidade reconstituir(EstadoPersistidoDaConta s) {
        Objects.requireNonNull(s);
        var c = new ContaDeFidelidade(s.clienteId());
        Validacao.exigir(s.saldo() >= 0, "saldo persistido inválido");
        var vistos = new java.util.HashSet<String>();
        long calculado = 0;
        try {
            for (var m : s.extrato()) {
                Validacao.exigir(vistos.add(m.tipo().name() + ":" + m.origem()), "movimentação duplicada no extrato");
                if (m.tipo() == MovimentacaoDePontos.Tipo.CREDITO_POR_ENTREGA) {
                    var valor = s.entregasCreditadas().get(m.origem());
                    Validacao.exigir(valor != null && valor.signum() >= 0
                            && valor.setScale(0, RoundingMode.DOWN).longValueExact() == m.pontos(), "crédito persistido inconsistente");
                } else {
                    var r = s.resgates().get(m.origem());
                    Validacao.exigir(r != null && r.oferta().custoEmPontos() == m.pontos(), "movimentação de resgate inconsistente");
                    if (m.tipo() == MovimentacaoDePontos.Tipo.DEVOLUCAO_DO_RESGATE) {
                        Validacao.exigir(r.estado() == Resgate.Estado.CANCELADO
                                && vistos.contains(MovimentacaoDePontos.Tipo.DEBITO_POR_RESGATE.name() + ":" + r.id()),
                                "devolução sem cancelamento válido");
                    }
                }
                calculado = m.tipo() == MovimentacaoDePontos.Tipo.DEBITO_POR_RESGATE
                        ? Math.subtractExact(calculado, m.pontos()) : Math.addExact(calculado, m.pontos());
                Validacao.exigir(calculado >= 0, "o extrato contém saldo negativo");
            }
        } catch (ArithmeticException erro) { throw new RegraDeNegocioException("saldo persistido excede o limite suportado"); }
        Validacao.exigir(calculado == s.saldo(), "saldo divergente do extrato");
        s.entregasCreditadas().forEach((pedido, valor) -> {
            Validacao.texto(pedido, "pedido persistido inválido");
            Validacao.exigir(vistos.contains(MovimentacaoDePontos.Tipo.CREDITO_POR_ENTREGA.name() + ":" + pedido), "entrega sem crédito no extrato");
        });
        s.resgates().forEach((id, r) -> {
            Validacao.exigir(id.equals(r.id()) && vistos.contains(MovimentacaoDePontos.Tipo.DEBITO_POR_RESGATE.name() + ":" + id), "resgate sem débito no extrato");
            boolean devolvido = vistos.contains(MovimentacaoDePontos.Tipo.DEVOLUCAO_DO_RESGATE.name() + ":" + id);
            Validacao.exigir(devolvido == (r.estado() == Resgate.Estado.CANCELADO), "cancelamento sem devolução no extrato");
            if (r.pedidoId() != null) Validacao.exigir(id.equals(s.historicoDeVinculos().get(r.pedidoId())), "vínculo atual ausente do histórico");
        });
        s.historicoDeVinculos().forEach((pedido, id) -> {
            Validacao.texto(pedido, "pedido do vínculo inválido");
            Validacao.exigir(s.resgates().containsKey(id), "vínculo sem resgate");
        });
        c.saldo = s.saldo(); c.entregasCreditadas.putAll(s.entregasCreditadas()); c.resgates.putAll(s.resgates());
        c.historicoDeVinculos.putAll(s.historicoDeVinculos()); c.extrato.addAll(s.extrato()); return c;
    }

    /**
     * Entrada exclusiva de uma confirmação de entrega validada pela aplicação.
     * O valor já deve ser líquido de descontos, sem taxa e sem itens gratuitos.
     * Retorna false para repetição equivalente; valor divergente é conflito.
     */
    public synchronized boolean creditarEntrega(String pedidoId, BigDecimal valorProdutosPagos,
            Instant momento) {
        pedidoId = Validacao.texto(pedidoId, "informe o pedido entregue");
        Objects.requireNonNull(momento);
        Validacao.exigir(valorProdutosPagos != null && valorProdutosPagos.signum() >= 0,
                "o valor dos produtos pagos não pode ser negativo");
        BigDecimal anterior = entregasCreditadas.get(pedidoId);
        if (anterior != null) {
            Validacao.exigir(anterior.compareTo(valorProdutosPagos) == 0,
                    "o pedido já foi creditado com outro valor");
            return false;
        }
        long pontos;
        long novoSaldo;
        try {
            pontos = valorProdutosPagos.setScale(0, RoundingMode.DOWN).longValueExact();
            novoSaldo = Math.addExact(saldo, pontos);
        } catch (ArithmeticException erro) {
            throw new RegraDeNegocioException("o saldo de pontos excede o limite suportado");
        }
        MovimentacaoDePontos movimento = new MovimentacaoDePontos(
                MovimentacaoDePontos.Tipo.CREDITO_POR_ENTREGA, pedidoId, pontos, momento);
        entregasCreditadas.put(pedidoId, valorProdutosPagos);
        extrato.add(movimento);
        saldo = novoSaldo;
        return true;
    }

    /** O id identifica a confirmação e deve ser reutilizado em tentativas repetidas. */
    public synchronized Resgate resgatar(String resgateId, Recompensa recompensa, Instant momento) {
        resgateId = Validacao.texto(resgateId, "informe o identificador do resgate");
        Objects.requireNonNull(recompensa);
        Objects.requireNonNull(momento);
        Resgate existente = resgates.get(resgateId);
        if (existente != null) {
            Validacao.exigir(existente.oferta().recompensaId().equals(recompensa.oferta().recompensaId()),
                    "o identificador do resgate já foi usado para outra recompensa");
            // Mesmo após edição/desativação/cancelamento, replay retorna a confirmação original.
            return existente;
        }
        OfertaDaRecompensa oferta = recompensa.paraNovoResgate();
        Validacao.exigir(saldo >= oferta.custoEmPontos(), "saldo de pontos insuficiente");
        Resgate novo = new Resgate(resgateId, oferta, Resgate.Estado.PENDENTE, momento);
        MovimentacaoDePontos movimento = new MovimentacaoDePontos(
                MovimentacaoDePontos.Tipo.DEBITO_POR_RESGATE, resgateId, oferta.custoEmPontos(), momento);
        resgates.put(resgateId, novo);
        extrato.add(movimento);
        saldo -= oferta.custoEmPontos();
        return novo;
    }

    public synchronized boolean cancelarResgate(String resgateId, Instant momento) {
        resgateId = Validacao.texto(resgateId, "informe o identificador do resgate");
        Objects.requireNonNull(momento);
        Resgate resgate = resgates.get(resgateId);
        Validacao.exigir(resgate != null, "resgate não encontrado");
        if (resgate.estado() == Resgate.Estado.CANCELADO) return false;
        Validacao.exigir(resgate.estado() == Resgate.Estado.PENDENTE,
                "somente resgate pendente pode ser cancelado");
        long novoSaldo;
        try { novoSaldo = Math.addExact(saldo, resgate.oferta().custoEmPontos()); }
        catch (ArithmeticException erro) {
            throw new RegraDeNegocioException("o saldo de pontos excede o limite suportado");
        }
        MovimentacaoDePontos movimento = new MovimentacaoDePontos(
                MovimentacaoDePontos.Tipo.DEVOLUCAO_DO_RESGATE, resgateId,
                resgate.oferta().custoEmPontos(), momento);
        resgates.put(resgateId, resgate.cancelado());
        extrato.add(movimento);
        saldo = novoSaldo;
        return true;
    }

    /** A aplicação valida estado do pedido e disponibilidade do produto na unidade. */
    public synchronized boolean vincularResgate(String resgateId, String pedidoId,
            String clienteDoPedido, boolean pedidoElegivel, boolean produtoDisponivel) {
        pedidoId = Validacao.texto(pedidoId, "informe o pedido do resgate");
        Validacao.exigir(clienteId.equals(clienteDoPedido), "o pedido pertence a outro cliente");
        Resgate r = exigirResgate(resgateId);
        String anterior = historicoDeVinculos.get(pedidoId);
        if (anterior != null) {
            Validacao.exigir(anterior.equals(resgateId), "o pedido já recebeu outro resgate");
            return false;
        }
        Validacao.exigir(r.estado() == Resgate.Estado.PENDENTE, "o resgate não está pendente");
        if (!pedidoElegivel || !produtoDisponivel) return false;
        resgates.put(resgateId, new Resgate(r.id(), r.oferta(), Resgate.Estado.VINCULADO,
                r.confirmadoEm(), pedidoId));
        historicoDeVinculos.put(pedidoId, resgateId);
        return true;
    }

    public enum MotivoDaLiberacao { PEDIDO_CANCELADO, FALHA_DEFINITIVA, ESTOQUE_INSUFICIENTE }

    /** Não devolve pontos. O resgate volta a aguardar outro pedido. */
    public synchronized boolean liberarResgate(String resgateId, String pedidoId,
            MotivoDaLiberacao motivo) {
        Objects.requireNonNull(motivo);
        Resgate r = exigirVinculoHistorico(resgateId, pedidoId);
        if (!pedidoId.equals(r.pedidoId())) return false;
        Validacao.exigir(r.estado() == Resgate.Estado.VINCULADO, "resgate entregue não pode ser liberado");
        resgates.put(resgateId, new Resgate(r.id(), r.oferta(), Resgate.Estado.PENDENTE, r.confirmadoEm()));
        return true;
    }

    /** Só chamar após confirmação de entrega; falha temporária não altera o vínculo. */
    public synchronized boolean concluirResgate(String resgateId, String pedidoId) {
        Resgate r = exigirVinculoHistorico(resgateId, pedidoId);
        if (!pedidoId.equals(r.pedidoId())) return false;
        if (r.estado() == Resgate.Estado.ENTREGUE) return false;
        resgates.put(resgateId, new Resgate(r.id(), r.oferta(), Resgate.Estado.ENTREGUE,
                r.confirmadoEm(), pedidoId));
        return true;
    }

    private Resgate exigirResgate(String id) {
        Validacao.texto(id, "informe o identificador do resgate");
        Resgate r = resgates.get(id);
        Validacao.exigir(r != null, "resgate não encontrado");
        return r;
    }

    private Resgate exigirVinculoHistorico(String id, String pedido) {
        Validacao.texto(pedido, "informe o pedido do resgate");
        Resgate r = exigirResgate(id);
        Validacao.exigir(id.equals(historicoDeVinculos.get(pedido)), "pedido sem vínculo com este resgate");
        return r;
    }

    public String clienteId() { return clienteId; }
    public synchronized long saldo() { return saldo; }
    public synchronized List<MovimentacaoDePontos> extrato() { return List.copyOf(extrato); }
    public synchronized List<Resgate> resgates() { return List.copyOf(resgates.values()); }
    public synchronized Optional<Resgate> resgate(String id) { return Optional.ofNullable(resgates.get(id)); }
}
