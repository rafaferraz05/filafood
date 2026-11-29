package br.edu.cesar.filafood.aplicacao.recorrencia;

import br.edu.cesar.filafood.dominio.recorrencia.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/** Cliente deve vir da sessão autenticada. Preços/retorno da F4 são entradas internas confiáveis. */
@Service
public class RecorrenciaServicoAplicacao {
    private final PlanosRecorrentesRepositorioAplicacao repositorio;
    private final Clock relogio;
    @Autowired
    public RecorrenciaServicoAplicacao(PlanosRecorrentesRepositorioAplicacao repositorio) {
        this(repositorio, Clock.systemUTC());
    }
    public RecorrenciaServicoAplicacao(PlanosRecorrentesRepositorioAplicacao repositorio, Clock relogio) {
        this.repositorio = Objects.requireNonNull(repositorio); this.relogio = Objects.requireNonNull(relogio);
    }
    public record NovoPlano(String nome, String enderecoId, List<ItemDoPlano> itens,
            AgendaSemanal agenda, BigDecimal limiteProdutos) {
        public NovoPlano { itens = List.copyOf(itens); }
    }
    @Transactional
    public String cadastrar(String clienteAutenticado, NovoPlano dados) {
        String id = UUID.randomUUID().toString();
        var p = new PlanoRecorrente(id, clienteAutenticado, dados.nome(), dados.enderecoId(),
                dados.itens(), dados.agenda(), dados.limiteProdutos(), relogio.instant());
        repositorio.inserir(p); return id;
    }
    @Transactional(readOnly = true)
    public List<EstadoPersistidoDoPlano> listar(String clienteAutenticado) {
        exigirCliente(clienteAutenticado);
        return repositorio.listarDoCliente(clienteAutenticado).stream().map(PlanoRecorrente::estadoPersistido).toList();
    }
    @Transactional(readOnly = true)
    public EstadoPersistidoDoPlano consultar(String clienteAutenticado, String id) {
        exigirCliente(clienteAutenticado);
        return repositorio.buscarDoCliente(id, clienteAutenticado).orElseThrow(RecorrenciaServicoAplicacao::naoEncontrado).estadoPersistido();
    }
    @Transactional
    public void pausar(String cliente, String id) { alterar(cliente, id, p -> p.pausar(relogio.instant())); }
    @Transactional
    public void retomar(String cliente, String id) { alterar(cliente, id, p -> p.retomar(relogio.instant())); }
    @Transactional
    public void cancelar(String cliente, String id) { alterar(cliente, id, p -> p.cancelar(relogio.instant())); }
    @Transactional
    public void pular(String cliente, String id, LocalDate data) { alterar(cliente, id, p -> p.pular(data, relogio.instant())); }
    @Transactional
    public Ocorrencia avaliar(String cliente, String id, LocalDate data, Map<String, BigDecimal> precosVigentes) {
        var p = bloquear(cliente, id);
        var o = p.avaliarOcorrencia(data, precosVigentes, relogio.instant());
        repositorio.atualizar(p); return o;
    }
    @Transactional
    public Ocorrencia registrarPedido(String cliente, String id, LocalDate data, String pedidoId) {
        var p = bloquear(cliente, id); var o = p.registrarPedido(data, pedidoId);
        repositorio.atualizar(p); return o;
    }
    private void alterar(String cliente, String id, Consumer<PlanoRecorrente> alteracao) {
        var p = bloquear(cliente, id); alteracao.accept(p); repositorio.atualizar(p);
    }
    private PlanoRecorrente bloquear(String cliente, String id) {
        exigirCliente(cliente);
        return repositorio.bloquearDoCliente(id, cliente).orElseThrow(RecorrenciaServicoAplicacao::naoEncontrado);
    }
    private static void exigirCliente(String cliente) {
        if (cliente == null || cliente.isBlank()) throw new RegraDeRecorrenciaException("informe o cliente autenticado");
    }
    private static RegraDeRecorrenciaException naoEncontrado() {
        return new RegraDeRecorrenciaException("plano não encontrado para o cliente");
    }
}
