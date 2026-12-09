package br.edu.cesar.filafood.aplicacao.recorrencia;

import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoClienteServicoAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import br.edu.cesar.filafood.dominio.recorrencia.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidosRecorrentesServicoAplicacao {
    private final RecorrenciaServicoAplicacao controles;
    private final PlanosRecorrentesRepositorioAplicacao planos;
    private final AgendamentoDePlanos agendamento;
    private final PedidoClienteServicoAplicacao pedidos;
    private final Clock relogio;
    private final br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao fidelidade;

    @Autowired public PedidosRecorrentesServicoAplicacao(RecorrenciaServicoAplicacao controles,
            PlanosRecorrentesRepositorioAplicacao planos, AgendamentoDePlanos agendamento,
            PedidoClienteServicoAplicacao pedidos, br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao fidelidade) {
        this(controles, planos, agendamento, pedidos, fidelidade, Clock.systemUTC());
    }
    public PedidosRecorrentesServicoAplicacao(RecorrenciaServicoAplicacao controles,
            PlanosRecorrentesRepositorioAplicacao planos, AgendamentoDePlanos agendamento,
            PedidoClienteServicoAplicacao pedidos, br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao fidelidade, Clock relogio) {
        this.controles = controles; this.planos = planos; this.agendamento = agendamento;
        this.pedidos = pedidos; this.relogio = relogio; this.fidelidade = fidelidade;
    }
    @Transactional
    public String cadastrar(UUID cliente, RecorrenciaServicoAplicacao.NovoPlano dados, EntregaDoPlano entrega) {
        Objects.requireNonNull(cliente); Objects.requireNonNull(entrega);
        if (dados.nome() == null || dados.nome().length() > 200)
            throw new RegraDeRecorrenciaException("o nome do plano deve ter até 200 caracteres");
        // Valida produtos ativos, região e uma única unidade usando as regras da F4.
        Pedido rascunho = rascunho(cliente.toString(), UUID.randomUUID().toString(), entrega);
        for (var item : dados.itens()) pedidos.adicionar(rascunho, item.produtoId(), item.quantidade());
        String id = controles.cadastrar(cliente.toString(), new RecorrenciaServicoAplicacao.NovoPlano(
                dados.nome(), UUID.randomUUID().toString(), dados.itens(), dados.agenda(), dados.limiteProdutos()));
        agendamento.configurar(id, entrega);
        return id;
    }
    @Transactional(readOnly = true)
    public Optional<AgendamentoDePlanos.Situacao> situacao(UUID cliente, String id) {
        controles.consultar(cliente.toString(), id); // Impede consulta de endereço de outro cliente.
        return agendamento.consultar(id);
    }
    /** Escolha explícita para um único pedido; a F8 confere novamente ao vincular. */
    @Transactional
    public void escolherResgate(UUID cliente, String id, String resgateId) {
        var plano = planos.bloquearDoCliente(id, cliente.toString())
                .orElseThrow(() -> new RegraDeRecorrenciaException("plano não encontrado para o cliente"));
        if (plano.estado() == PlanoRecorrente.Estado.CANCELADO || agendamento.consultar(id).isEmpty())
            throw new RegraDeRecorrenciaException("o plano não aceita recompensa");
        if (resgateId != null) {
            var resgate = fidelidade.consultarConta(cliente.toString()).resgates().get(resgateId);
            if (resgate == null || resgate.estado() != br.edu.cesar.filafood.dominio.fidelidade.Resgate.Estado.PENDENTE)
                throw new RegraDeRecorrenciaException("escolha um resgate pendente da sua conta");
        }
        agendamento.definirResgate(id, resgateId);
    }
    @Transactional(readOnly = true)
    public List<AgendamentoDePlanos.Referencia> candidatos(String depoisDe) {
        return agendamento.candidatosDepoisDe(depoisDe, 100);
    }
    /** Chamado pelo agendador. Lock da raiz serializa geração, pausa, pulo e cancelamento.
     * Pedido, itens, cozinha e ocorrência são confirmados ou desfeitos juntos. */
    @Transactional
    public Optional<Ocorrencia> processar(String cliente, String id) {
        var plano = planos.bloquearDoCliente(id, cliente)
                .orElseThrow(() -> new RegraDeRecorrenciaException("plano não encontrado para o cliente"));
        var entrega = agendamento.consultar(id);
        if (entrega.isEmpty() || plano.estado() != PlanoRecorrente.Estado.ATIVO) return Optional.empty();
        Instant agora = relogio.instant();
        LocalDate data = agora.atZone(plano.agenda().fuso()).toLocalDate();
        if (!plano.agenda().contem(data)) return Optional.empty();
        var anterior = plano.historico().stream().filter(o -> o.chave().data().equals(data)).findFirst();
        if (anterior.isPresent()) return anterior; // Não recria pedido nem reavalia decisão congelada.
        Instant horario = plano.agenda().momentoDaGeracao(data);
        if (agora.isBefore(horario) || !horario.isAfter(plano.estadoPersistido().autorizadasDepoisDe()))
            return Optional.empty();
        var rascunho = rascunho(cliente, UUID.randomUUID().toString(), entrega.orElseThrow().entrega());
        plano.itens().forEach(i -> rascunho.adicionar(i.produtoId(), i.quantidade()));
        var pedido = pedidos.enviarRecorrente(UUID.fromString(cliente), rascunho, entrega.orElseThrow().resgateId(), precos ->
                plano.avaliarOcorrencia(data, precos, agora).estado() == Ocorrencia.Estado.AUTORIZADA);
        pedido.ifPresent(p -> plano.registrarPedido(data, p.toString()));
        planos.atualizar(plano);
        if (pedido.isPresent()) agendamento.definirResgate(id, null);
        agendamento.registrarTentativa(id, agora, null);
        return plano.historico().stream().filter(o -> o.chave().data().equals(data)).findFirst();
    }
    /** Nova transação, invocada pelo agendador somente depois do rollback da geração. */
    @Transactional
    public void registrarFalha(String id, String mensagem) {
        agendamento.registrarTentativa(id, relogio.instant(), mensagem);
    }
    private static Pedido rascunho(String cliente, String id, EntregaDoPlano entrega) {
        var p = new Pedido(id, cliente);
        p.editarDados(entrega.nomeCliente(), entrega.endereco(), entrega.regiao());
        return p;
    }
}
