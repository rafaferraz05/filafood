package br.edu.cesar.filafood.aplicacao.fidelidade;

import br.edu.cesar.filafood.dominio.fidelidade.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.*;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Fronteira transacional. Identidade e fatos externos devem vir de adaptadores confiáveis. */
@Service
public class FidelidadeServicoAplicacao {
    private final FidelidadeRepositorioAplicacao repositorio;
    private final Clock relogio;
    @Autowired
    public FidelidadeServicoAplicacao(FidelidadeRepositorioAplicacao repositorio) { this(repositorio, Clock.systemUTC()); }
    public FidelidadeServicoAplicacao(FidelidadeRepositorioAplicacao repositorio, Clock relogio) {
        this.repositorio = Objects.requireNonNull(repositorio); this.relogio = Objects.requireNonNull(relogio);
    }
    @Transactional(readOnly = true)
    public EstadoPersistidoDaConta consultarConta(String clienteAutenticado) {
        String cliente = texto(clienteAutenticado, "informe o cliente autenticado");
        return repositorio.consultarConta(cliente).orElseGet(() -> new ContaDeFidelidade(cliente)).estadoPersistido();
    }
    @Transactional(readOnly = true)
    public List<EstadoPersistidoDaRecompensa> catalogo() {
        return repositorio.listarRecompensasAtivas().stream().map(Recompensa::estadoPersistido).toList();
    }
    /** Consulta administrativa, incluindo ofertas inativas para permitir reativação. */
    @Transactional(readOnly = true)
    public List<EstadoPersistidoDaRecompensa> catalogoAdministrativo() {
        return repositorio.listarRecompensasNaoExcluidas().stream().map(Recompensa::estadoPersistido).toList();
    }
    @Transactional
    public Resgate resgatar(String clienteAutenticado, String resgateId, String recompensaId) {
        String id = texto(resgateId, "informe o identificador do resgate");
        String oferta = texto(recompensaId, "informe a recompensa");
        return alterarConta(clienteAutenticado, c -> {
            var anterior = c.resgate(id);
            if (anterior.isPresent()) {
                if (!anterior.get().oferta().recompensaId().equals(oferta))
                    throw new RegraDeNegocioException("o identificador do resgate já foi usado para outra recompensa");
                return anterior.get();
            }
            // Ordem global: conta primeiro, recompensa depois. Administração só bloqueia recompensa.
            return c.resgatar(id, recompensa(oferta), relogio.instant());
        });
    }
    @Transactional
    public boolean cancelarResgate(String clienteAutenticado, String resgateId) {
        String id = texto(resgateId, "informe o identificador do resgate");
        return alterarConta(clienteAutenticado, c -> c.cancelarResgate(id, relogio.instant()));
    }
    /** Chamada interna após entrega validada pela F2. Crédito e conclusão do resgate são atômicos. */
    @Transactional
    public void confirmarEntrega(String clienteDoPedido, String pedidoId, BigDecimal valorProdutosPagos, String resgateId) {
        String pedido = texto(pedidoId, "informe o pedido entregue");
        String resgate = resgateId == null ? null : texto(resgateId, "informe o identificador do resgate");
        alterarConta(clienteDoPedido, c -> {
            c.creditarEntrega(pedido, valorProdutosPagos, relogio.instant());
            if (resgate != null) c.concluirResgate(resgate, pedido);
            return null;
        });
    }
    /** Chamada interna: estado do pedido e disponibilidade são consultados pela aplicação integradora. */
    @Transactional
    public boolean vincularResgate(String cliente, String resgateId, String pedidoId,
            String clienteDoPedido, boolean pedidoElegivel, boolean produtoDisponivel) {
        String id = texto(resgateId, "informe o identificador do resgate");
        String pedido = texto(pedidoId, "informe o pedido do resgate");
        return alterarConta(cliente, c -> c.vincularResgate(id, pedido, clienteDoPedido, pedidoElegivel, produtoDisponivel));
    }
    @Transactional
    public boolean liberarResgate(String cliente, String resgateId, String pedidoId, ContaDeFidelidade.MotivoDaLiberacao motivo) {
        String id = texto(resgateId, "informe o identificador do resgate");
        String pedido = texto(pedidoId, "informe o pedido do resgate");
        return alterarConta(cliente, c -> c.liberarResgate(id, pedido, motivo));
    }
    /** Administração: o chamador deve verificar permissão de gestor e consultar produto ativo. */
    @Transactional
    public String cadastrarRecompensa(String nome, String produtoId, int quantidade, long custo, boolean produtoAtivo) {
        String id = UUID.randomUUID().toString();
        repositorio.inserirRecompensa(new Recompensa(id, nome, produtoId, quantidade, custo, produtoAtivo)); return id;
    }
    @Transactional
    public void editarRecompensa(String id, String nome, String produtoId, int quantidade, long custo, boolean produtoAtivo) {
        var r = recompensa(id); r.editar(nome, produtoId, quantidade, custo, produtoAtivo); repositorio.atualizarRecompensa(r);
    }
    public enum AcaoDoCatalogo { DESATIVAR, REATIVAR, EXCLUIR }
    @Transactional
    public void alterarEstadoDaRecompensa(String id, AcaoDoCatalogo acao) {
        var r = recompensa(id);
        switch (Objects.requireNonNull(acao)) {
            case DESATIVAR -> r.desativar();
            case REATIVAR -> r.reativar();
            case EXCLUIR -> r.excluir();
        }
        repositorio.atualizarRecompensa(r);
    }
    private Recompensa recompensa(String id) {
        return repositorio.bloquearRecompensa(texto(id, "informe a recompensa"))
                .orElseThrow(() -> new RegraDeNegocioException("recompensa não encontrada"));
    }
    private <T> T alterarConta(String cliente, Function<ContaDeFidelidade, T> operacao) {
        var c = repositorio.bloquearOuCriarConta(texto(cliente, "informe o cliente autenticado"));
        T resultado = operacao.apply(c); repositorio.atualizarConta(c); return resultado;
    }
    private static String texto(String valor, String mensagem) {
        if (valor == null || valor.isBlank()) throw new RegraDeNegocioException(mensagem);
        return valor.strip();
    }
}
