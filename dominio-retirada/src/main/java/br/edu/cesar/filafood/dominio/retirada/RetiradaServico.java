package br.edu.cesar.filafood.dominio.retirada;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Serviço de domínio da retirada: emite a senha (RN 1), monta a lista de chamada (RN 2), entrega
 * (RN 3), sinaliza o prazo (RN 4) e remove da lista (RN 5), sempre pela porta {@link RetiradaRepositorio}.
 * Não conhece Spring: é instanciado no composition root da apresentação.
 */
public class RetiradaServico {

    private final RetiradaRepositorio repositorio;
    private final Clock relogio;

    public RetiradaServico(RetiradaRepositorio repositorio, Clock relogio) {
        if (repositorio == null || relogio == null) {
            throw new IllegalArgumentException("repositório e relógio são obrigatórios");
        }
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    /**
     * F14 RN 1: senha sequencial por unidade e por dia, que não se repete no mesmo dia. Repetir a
     * chamada para o mesmo pedido devolve a mesma senha. Só pedido de retirada recebe senha.
     */
    public Retirada emitirSenha(String pedidoId, String unidadeId, boolean pedidoDeRetirada) {
        if (!pedidoDeRetirada) {
            throw new RegraDeNegocioException("só pedido de retirada recebe senha");
        }
        var existente = repositorio.porPedidoParaAlterar(pedidoId);
        if (existente.isPresent()) {
            return existente.get();
        }
        var hoje = LocalDate.now(relogio);
        int proxima = repositorio.ultimaSenhaDoDia(unidadeId, hoje) + 1;
        if (proxima > Senha.MAXIMA) {
            throw new RegraDeNegocioException("as senhas do dia acabaram");
        }
        var retirada = Retirada.emitir(RetiradaId.novo(), pedidoId, unidadeId, new Senha(proxima), hoje);
        repositorio.salvar(retirada);
        return retirada;
    }

    /** F14 RN 2: o pedido concluído passa a aguardar a retirada. */
    public Retirada marcarPronto(String pedidoId) {
        var retirada = repositorio.porPedidoParaAlterar(pedidoId)
                .orElseThrow(() -> new RegraDeNegocioException("o pedido não tem senha de retirada"));
        retirada.ficarPronta(relogio.instant());
        repositorio.salvar(retirada);
        return retirada;
    }

    /** F14 RN 2: do mais antigo para o mais recente. */
    public List<Retirada> listaDeChamada(String unidadeId) {
        return repositorio.aguardandoDaUnidade(unidadeId).stream()
                .sorted(Comparator.comparing(Retirada::getConcluidoEm)).toList();
    }

    /** F14 RN 4: os da lista de chamada que passaram do prazo sem retirada. */
    public List<Retirada> naoRetirados(String unidadeId) {
        var agora = relogio.instant();
        return listaDeChamada(unidadeId).stream().filter(r -> r.naoRetirado(agora)).toList();
    }

    /** F14 RN 3: o atendente informa a senha e entrega o produto. */
    public Retirada entregar(String unidadeId, String senha, String funcionarioId) {
        var retirada = buscar(unidadeId, senha);
        retirada.entregar(funcionarioId, relogio.instant());
        repositorio.salvar(retirada);
        return retirada;
    }

    /** F14 RN 5: o atendente tira da lista um pedido que não será entregue. */
    public Retirada remover(String unidadeId, String senha, String funcionarioId) {
        var retirada = buscar(unidadeId, senha);
        retirada.remover(funcionarioId, relogio.instant());
        repositorio.salvar(retirada);
        return retirada;
    }

    /**
     * Procura entre os que aguardam retirada. Se a mesma senha aguarda em dias diferentes, vale a do
     * dia mais recente.
     */
    private Retirada buscar(String unidadeId, String textoDaSenha) {
        var senha = Senha.de(textoDaSenha);
        return repositorio.aguardandoDaUnidadeParaAlterar(unidadeId).stream()
                .filter(r -> r.getSenha().equals(senha))
                .max(Comparator.comparing(Retirada::getDia))
                .orElseThrow(() -> new RegraDeNegocioException("a senha " + senha + " não está aguardando retirada"));
    }
}
