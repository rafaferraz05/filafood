package br.edu.cesar.filafood.aplicacao.preparo;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.estoque.preparo.PreparoServicoAplicacao;
import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.fila.EstadoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.ItemDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.OrdemDaFila;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;

/**
 * Serviço de aplicação da fila de preparo (F11 RN 4 e RN 5).
 *
 * <p>Iniciar o preparo aciona a baixa da F1 pelo {@link PreparoServicoAplicacao}, que muda o estado
 * do pedido; quando o último item fica pronto, a conclusão também passa pela F1, que encaminha o
 * pedido de entrega à fila de despacho da F2. A F11 grava só o que é dela: os itens prontos.
 */
public class FilaDePreparoServicoAplicacao {

    private final PedidoNaCozinhaRepositorio pedidos;
    private final PreparoServicoAplicacao preparo;
    private final PainelDoGestorServicoAplicacao painel;
    private final Clock relogio;

    public FilaDePreparoServicoAplicacao(PedidoNaCozinhaRepositorio pedidos, PreparoServicoAplicacao preparo,
            PainelDoGestorServicoAplicacao painel, Clock relogio) {
        this.pedidos = pedidos;
        this.preparo = preparo;
        this.painel = painel;
        this.relogio = relogio;
    }

    /** A fila da cozinha, recalculada a cada consulta; vazia a estação, é a fila da unidade inteira. */
    @Transactional
    public FilaDaCozinha consultar(String unidadeId, Optional<String> estacaoId) {
        Instant agora = relogio.instant();
        painel.vigiar(unidadeId);
        List<PedidoNaCozinha> abertos = pedidos.abertosDaUnidade(unidadeId);
        Optional<EstacaoId> estacao = estacaoId.filter(id -> !id.isBlank()).map(EstacaoId::de);
        List<PedidoNaCozinha> ordenados = estacao.map(id -> OrdemDaFila.daEstacao(abertos, id, agora))
                .orElseGet(() -> OrdemDaFila.ordenar(abertos, agora));
        List<FilaDaCozinha.PedidoNaFila> fila = ordenados.stream().map(pedido -> naFila(pedido, agora)).toList();
        List<FilaDaCozinha.ItemEmPreparo> emPreparo = abertos.stream()
                .filter(pedido -> pedido.estado() == EstadoNaCozinha.EM_PREPARO)
                .sorted(OrdemDaFila.criterio(agora))
                .flatMap(pedido -> pedido.itens().stream()
                        .filter(item -> estacao.map(id -> id.equals(item.estacaoId())).orElse(true))
                        .map(item -> new FilaDaCozinha.ItemEmPreparo(pedido.pedidoId(), item.id().toString(),
                                item.quantidade() + " " + item.nome(), item.estacaoId().toString(),
                                item.nomeDaEstacao(), pedido.prazoPrometido(), pedido.atrasadoEm(agora),
                                item.isPronto())))
                .toList();
        long atrasados = abertos.stream().filter(pedido -> pedido.atrasadoEm(agora)).count();
        return new FilaDaCozinha(agora, fila, emPreparo, atrasados);
    }

    /**
     * Inicia o preparo com a baixa do estoque. Recusada a baixa, o pedido fica recusado com o motivo,
     * que é devolvido para a tela; o preparo não começa.
     */
    @Transactional
    public Optional<String> iniciar(String pedidoId) {
        PedidoNaCozinha pedido = obter(pedidoId);
        return pedido.iniciarPreparo(relogio.instant(), () -> preparo.iniciar(pedidoId));
    }

    /**
     * A estação marca um item pronto; o último conclui o pedido pela F1.
     *
     * @return {@code true} quando o pedido foi concluído
     */
    @Transactional
    public boolean marcarPronto(String pedidoId, String itemId, String estacaoId) {
        PedidoNaCozinha pedido = obter(pedidoId);
        boolean concluiu = pedido.marcarPronto(UUID.fromString(itemId), EstacaoId.de(estacaoId), relogio.instant());
        pedidos.salvar(pedido);
        if (concluiu) {
            preparo.concluir(pedidoId);
        }
        return concluiu;
    }

    private PedidoNaCozinha obter(String pedidoId) {
        return pedidos.porId(pedidoId).orElseThrow(() -> new RegraDeNegocioException("pedido não está na cozinha"));
    }

    private static FilaDaCozinha.PedidoNaFila naFila(PedidoNaCozinha pedido, Instant agora) {
        Map<String, List<String>> porEstacao = new LinkedHashMap<>();
        for (ItemDePreparo item : pedido.itens()) {
            porEstacao.computeIfAbsent(item.nomeDaEstacao(), estacao -> new java.util.ArrayList<>())
                    .add(item.quantidade() + " " + item.nome());
        }
        return new FilaDaCozinha.PedidoNaFila(pedido.pedidoId(), pedido.destino().rotulo(), pedido.recebidoEm(),
                pedido.prazoPrometido(), pedido.folgaEm(agora), pedido.atrasadoEm(agora),
                porEstacao.entrySet().stream()
                        .map(entrada -> new FilaDaCozinha.ItensDaEstacao(entrada.getKey(), entrada.getValue())).toList());
    }
}
