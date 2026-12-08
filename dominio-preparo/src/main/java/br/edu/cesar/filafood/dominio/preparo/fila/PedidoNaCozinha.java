package br.edu.cesar.filafood.dominio.preparo.fila;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;

/**
 * Pedido como a cozinha o acompanha: hora de recebimento, prazo prometido gravado na chegada (RN 3),
 * itens de preparo e estado. O prazo não é recalculado depois.
 *
 * <p>Início e conclusão do preparo (RN 5): iniciar aciona a baixa da F1; se a baixa é recusada, o
 * pedido é recusado com o motivo. Em preparo, cada estação marca os seus itens prontos, e o pedido é
 * concluído quando o último fica pronto, com a hora real da conclusão.
 */
public class PedidoNaCozinha {

    private final String pedidoId;
    private final String unidadeId;
    private final Destino destino;
    private final Instant recebidoEm;
    private final Instant prazoPrometido;
    private final List<ItemDePreparo> itens;
    private EstadoNaCozinha estado = EstadoNaCozinha.ENVIADO;
    private Instant iniciadoEm;
    private Instant concluidoEm;
    private String motivoRecusa = "";

    public PedidoNaCozinha(String pedidoId, String unidadeId, Destino destino, Instant recebidoEm,
            Instant prazoPrometido, List<ItemDePreparo> itens) {
        if (pedidoId == null || pedidoId.isBlank() || unidadeId == null || unidadeId.isBlank()) {
            throw new IllegalArgumentException("o pedido na cozinha exige pedido e unidade");
        }
        if (destino == null || recebidoEm == null || prazoPrometido == null) {
            throw new IllegalArgumentException("o pedido na cozinha exige destino, recebimento e prazo");
        }
        if (itens == null || itens.isEmpty()) {
            throw new RegraDeNegocioException("adicione pelo menos um item");
        }
        this.pedidoId = pedidoId;
        this.unidadeId = unidadeId;
        this.destino = destino;
        this.recebidoEm = recebidoEm;
        this.prazoPrometido = prazoPrometido;
        this.itens = List.copyOf(itens);
    }

    public static PedidoNaCozinha reconstituir(String pedidoId, String unidadeId, Destino destino, Instant recebidoEm,
            Instant prazoPrometido, List<ItemDePreparo> itens, EstadoNaCozinha estado, Instant iniciadoEm,
            Instant concluidoEm, String motivoRecusa) {
        PedidoNaCozinha pedido = new PedidoNaCozinha(pedidoId, unidadeId, destino, recebidoEm, prazoPrometido, itens);
        pedido.estado = estado;
        pedido.iniciadoEm = iniciadoEm;
        pedido.concluidoEm = concluidoEm;
        pedido.motivoRecusa = motivoRecusa == null ? "" : motivoRecusa;
        return pedido;
    }

    /**
     * Inicia o preparo com a baixa do estoque. Recusada a baixa, nenhum insumo foi consumido e o
     * pedido fica recusado com o motivo; o preparo não começa.
     *
     * @return o motivo da recusa, ou vazio quando o preparo começou
     */
    public synchronized Optional<String> iniciarPreparo(Instant em, BaixaDoEstoque baixa) {
        if (estado != EstadoNaCozinha.ENVIADO) {
            throw new RegraDeNegocioException("o preparo só começa com o pedido enviado");
        }
        Optional<String> recusa = baixa.baixar();
        if (recusa.isPresent()) {
            motivoRecusa = recusa.get();
            estado = EstadoNaCozinha.RECUSADO;
            return recusa;
        }
        iniciadoEm = em;
        estado = EstadoNaCozinha.EM_PREPARO;
        return Optional.empty();
    }

    /**
     * A estação marca um item seu como pronto. Quando todos ficam prontos, o pedido é concluído.
     *
     * @return {@code true} quando este item concluiu o pedido
     */
    public synchronized boolean marcarPronto(UUID itemId, EstacaoId estacao, Instant em) {
        if (estado != EstadoNaCozinha.EM_PREPARO) {
            throw new RegraDeNegocioException("só é possível marcar item pronto com o pedido em preparo");
        }
        ItemDePreparo item = itens.stream().filter(i -> i.id().equals(itemId)).findFirst()
                .orElseThrow(() -> new RegraDeNegocioException("item do pedido não encontrado"));
        if (!item.estacaoId().equals(estacao)) {
            throw new RegraDeNegocioException("o item é preparado na estação " + item.nomeDaEstacao());
        }
        item.marcarPronto(em);
        if (itens.stream().allMatch(ItemDePreparo::isPronto)) {
            concluidoEm = em;
            estado = EstadoNaCozinha.CONCLUIDO;
            return true;
        }
        return false;
    }

    /** O pedido saiu da cozinha por cancelamento (F10 RN 6): deixa de gerar carga e alerta. */
    public synchronized void cancelar() {
        if (!estado.isAberto()) {
            throw new RegraDeNegocioException("pedido recusado ou cancelado não pode ser alterado");
        }
        estado = EstadoNaCozinha.CANCELADO;
    }

    /** Folga em minutos inteiros: prazo prometido menos a hora atual; negativa quando atrasado. */
    public long folgaEm(Instant agora) {
        return Math.floorDiv(Duration.between(agora, prazoPrometido).getSeconds(), 60);
    }

    /** Atrasado: enviado ou em preparo, com a hora atual depois do prazo prometido. */
    public synchronized boolean atrasadoEm(Instant agora) {
        return estado.isAberto() && agora.isAfter(prazoPrometido);
    }

    /** Minutos de atraso, zero quando não está atrasado. */
    public synchronized long atrasoEm(Instant agora) {
        return atrasadoEm(agora) ? -folgaEm(agora) : 0;
    }

    /** Diferença, em minutos, entre a conclusão real e o prazo prometido; positiva quando atrasou. */
    public synchronized Optional<Long> diferencaNaConclusao() {
        return Optional.ofNullable(concluidoEm)
                .map(fim -> Math.floorDiv(Duration.between(prazoPrometido, fim).getSeconds(), 60));
    }

    /** Minutos de preparo dos itens ainda pendentes nesta estação. */
    public synchronized int pendenteNaEstacao(EstacaoId estacao) {
        if (!estado.isAberto()) {
            return 0;
        }
        return itens.stream().filter(item -> item.estacaoId().equals(estacao)).filter(item -> !item.isPronto())
                .mapToInt(ItemDePreparo::tempoTotalMinutos).sum();
    }

    public synchronized boolean temItemNaEstacao(EstacaoId estacao) {
        return itens.stream().anyMatch(item -> item.estacaoId().equals(estacao));
    }

    /** Quantidade de itens do pedido: o número de linhas, não a soma das quantidades. */
    public int quantidadeDeItens() {
        return itens.size();
    }

    public String pedidoId() {
        return pedidoId;
    }

    public String unidadeId() {
        return unidadeId;
    }

    public Destino destino() {
        return destino;
    }

    public Instant recebidoEm() {
        return recebidoEm;
    }

    public Instant prazoPrometido() {
        return prazoPrometido;
    }

    public List<ItemDePreparo> itens() {
        return itens;
    }

    public synchronized EstadoNaCozinha estado() {
        return estado;
    }

    public synchronized Optional<Instant> iniciadoEm() {
        return Optional.ofNullable(iniciadoEm);
    }

    public synchronized Optional<Instant> concluidoEm() {
        return Optional.ofNullable(concluidoEm);
    }

    public synchronized String motivoRecusa() {
        return motivoRecusa;
    }
}
