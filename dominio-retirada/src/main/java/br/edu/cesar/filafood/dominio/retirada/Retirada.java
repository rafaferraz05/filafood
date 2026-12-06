package br.edu.cesar.filafood.dominio.retirada;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Retirada de um pedido de retirada na unidade (raiz do agregado): a senha, o estado e quem entregou.
 */
public class Retirada {

    /** F14 RN 4: passado este prazo da conclusão sem retirada, o pedido é sinalizado. */
    public static final Duration PRAZO = Duration.ofMinutes(30);

    private final RetiradaId id;
    private final String pedidoId;
    private final String unidadeId;
    private final LocalDate dia;
    private final Senha senha;
    private EstadoDaRetirada estado;
    private Instant concluidoEm;
    private Instant retiradoEm;
    private Instant removidaEm;
    private String funcionarioId;

    private Retirada(RetiradaId id, String pedidoId, String unidadeId, LocalDate dia, Senha senha,
            EstadoDaRetirada estado, Instant concluidoEm, Instant retiradoEm, Instant removidaEm,
            String funcionarioId) {
        this.id = id;
        this.pedidoId = pedidoId;
        this.unidadeId = unidadeId;
        this.dia = dia;
        this.senha = senha;
        this.estado = estado;
        this.concluidoEm = concluidoEm;
        this.retiradoEm = retiradoEm;
        this.removidaEm = removidaEm;
        this.funcionarioId = funcionarioId;
    }

    /** F14 RN 1: a senha nasce com o pedido recebido, ainda aguardando o preparo. */
    public static Retirada emitir(RetiradaId id, String pedidoId, String unidadeId, Senha senha, LocalDate dia) {
        if (pedidoId == null || pedidoId.isBlank() || unidadeId == null || unidadeId.isBlank()) {
            throw new RegraDeNegocioException("informe o pedido e a unidade");
        }
        return new Retirada(id, pedidoId, unidadeId, dia, senha, EstadoDaRetirada.AGUARDANDO_PREPARO, null, null,
                null, null);
    }

    public static Retirada reconstituir(RetiradaId id, String pedidoId, String unidadeId, LocalDate dia, Senha senha,
            EstadoDaRetirada estado, Instant concluidoEm, Instant retiradoEm, Instant removidaEm,
            String funcionarioId) {
        return new Retirada(id, pedidoId, unidadeId, dia, senha, estado, concluidoEm, retiradoEm, removidaEm,
                funcionarioId);
    }

    /** F14 RN 2: o pedido concluído passa a aguardar a retirada. */
    public void ficarPronta(Instant concluidoEm) {
        if (estado != EstadoDaRetirada.AGUARDANDO_PREPARO) {
            throw new RegraDeNegocioException("o pedido não está aguardando preparo");
        }
        this.concluidoEm = concluidoEm;
        this.estado = EstadoDaRetirada.AGUARDANDO_RETIRADA;
    }

    /** F14 RN 3: só um pedido aguardando retirada pode ser entregue; grava data, hora e funcionário. */
    public void entregar(String funcionarioId, Instant agora) {
        exigirFuncionario(funcionarioId, "informe o funcionário que entrega o pedido");
        exigirAguardandoRetirada();
        this.retiradoEm = agora;
        this.funcionarioId = funcionarioId;
        this.estado = EstadoDaRetirada.ENTREGUE;
    }

    /** F14 RN 5: tira o pedido da lista de chamada; ele não pode mais ser entregue pela senha. */
    public void remover(String funcionarioId, Instant agora) {
        exigirFuncionario(funcionarioId, "informe o funcionário que remove o pedido");
        if (estado != EstadoDaRetirada.AGUARDANDO_RETIRADA) {
            throw new RegraDeNegocioException("só pedido aguardando retirada pode ser removido da lista");
        }
        this.removidaEm = agora;
        this.funcionarioId = funcionarioId;
        this.estado = EstadoDaRetirada.REMOVIDA;
    }

    /** F14 RN 4: 30 minutos ou mais depois da conclusão, sem retirada. Nada é cancelado. */
    public boolean naoRetirado(Instant agora) {
        return estado == EstadoDaRetirada.AGUARDANDO_RETIRADA
                && !agora.isBefore(concluidoEm.plus(PRAZO));
    }

    public long minutosAguardando(Instant agora) {
        return concluidoEm == null ? 0 : Duration.between(concluidoEm, agora).toMinutes();
    }

    private void exigirAguardandoRetirada() {
        if (estado != EstadoDaRetirada.AGUARDANDO_RETIRADA) {
            throw new RegraDeNegocioException("a senha " + senha + " não está aguardando retirada");
        }
    }

    private static void exigirFuncionario(String funcionarioId, String mensagem) {
        if (funcionarioId == null || funcionarioId.isBlank()) {
            throw new RegraDeNegocioException(mensagem);
        }
    }

    public RetiradaId getId() {
        return id;
    }

    public String getPedidoId() {
        return pedidoId;
    }

    public String getUnidadeId() {
        return unidadeId;
    }

    public LocalDate getDia() {
        return dia;
    }

    public Senha getSenha() {
        return senha;
    }

    public EstadoDaRetirada getEstado() {
        return estado;
    }

    public Instant getConcluidoEm() {
        return concluidoEm;
    }

    public Instant getRetiradoEm() {
        return retiradoEm;
    }

    public Instant getRemovidaEm() {
        return removidaEm;
    }

    public String getFuncionarioId() {
        return funcionarioId;
    }
}
