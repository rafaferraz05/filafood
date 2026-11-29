package br.edu.cesar.filafood.dominio.recorrencia;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/**
 * Agregado local: serializa controles e decisões por ocorrência nesta instância.
 * Não cria pedidos externos. Persistência precisa preservar a intenção AUTORIZADA
 * e uma chave única (planoId, data), com transação e controle de concorrência.
 */
public final class PlanoRecorrente {
    public enum Estado { ATIVO, PAUSADO, CANCELADO }
    private final String id, clienteId, nome, enderecoId;
    private final List<ItemDoPlano> itens;
    private final AgendaSemanal agenda;
    private final BigDecimal limiteProdutos;
    private final Map<LocalDate, Ocorrencia> ocorrencias = new TreeMap<>();
    private Estado estado = Estado.ATIVO;
    private Instant autorizadasDepoisDe;
    private Instant ultimaAlteracao;
    private final Instant confirmadoEm;

    /** Construir representa a confirmação, não a mera revisão de formulário. */
    public PlanoRecorrente(String id, String clienteId, String nome, String enderecoId,
            List<ItemDoPlano> itens, AgendaSemanal agenda, BigDecimal limiteProdutos, Instant agora) {
        this.id = Validacao.texto(id, "informe o identificador do plano");
        this.clienteId = Validacao.texto(clienteId, "informe o cliente do plano");
        this.nome = Validacao.texto(nome, "informe o nome do plano");
        this.enderecoId = Validacao.texto(enderecoId, "informe o endereço do plano");
        Validacao.exigir(itens != null && !itens.isEmpty(), "informe ao menos um item do plano");
        Validacao.exigir(itens.stream().allMatch(Objects::nonNull), "item do plano inválido");
        Validacao.exigir(itens.stream().map(ItemDoPlano::produtoId).distinct().count() == itens.size(),
                "o produto já está no plano");
        this.itens = List.copyOf(itens);
        this.agenda = Objects.requireNonNull(agenda);
        this.limiteProdutos = Validacao.dinheiro(limiteProdutos, true, "o limite de produtos deve ser positivo e ter até duas casas decimais");
        Objects.requireNonNull(agora);
        Validacao.exigir(!agenda.inicio().isBefore(agora.atZone(agenda.fuso()).toLocalDate()),
                "o início do plano não pode estar no passado");
        autorizadasDepoisDe = agora;
        ultimaAlteracao = agora;
        confirmadoEm = agora;
    }

    public synchronized EstadoPersistidoDoPlano estadoPersistido() {
        return new EstadoPersistidoDoPlano(id, clienteId, nome, enderecoId, itens, agenda,
                limiteProdutos, estado, confirmadoEm, autorizadasDepoisDe, ultimaAlteracao, historico());
    }

    /** Restaura fotografias sem executar novamente comandos ou gerar efeitos. */
    public static PlanoRecorrente reconstituir(EstadoPersistidoDoPlano s) {
        Objects.requireNonNull(s);
        var p = new PlanoRecorrente(s.id(), s.clienteId(), s.nome(), s.enderecoId(), s.itens(),
                s.agenda(), s.limiteProdutos(), s.confirmadoEm());
        Objects.requireNonNull(s.estado());
        Validacao.exigir(!s.autorizadasDepoisDe().isBefore(s.confirmadoEm())
                && !s.ultimaAlteracao().isBefore(s.autorizadasDepoisDe()), "cronologia persistida inválida");
        Set<String> pedidos = new HashSet<>();
        Set<String> produtos = new HashSet<>();
        p.itens.forEach(i -> produtos.add(i.produtoId()));
        for (Ocorrencia o : s.ocorrencias()) {
            Validacao.exigir(o.chave().planoId().equals(p.id) && p.agenda.contem(o.chave().data()),
                    "ocorrência incompatível com o plano");
            Validacao.exigir(!o.registradaEm().isBefore(s.confirmadoEm())
                    && !o.registradaEm().isAfter(s.ultimaAlteracao()), "cronologia da ocorrência inválida");
            if (o.estado() == Ocorrencia.Estado.PULADA) {
                Validacao.exigir(o.precosUnitarios().isEmpty() && o.totalProdutos().signum() == 0,
                        "ocorrência pulada não possui preços");
            } else {
                Validacao.exigir(o.precosUnitarios().keySet().equals(produtos), "preços incompatíveis com os itens do plano");
                BigDecimal total = BigDecimal.ZERO;
                for (ItemDoPlano item : p.itens) {
                    BigDecimal preco = Validacao.dinheiro(o.precosUnitarios().get(item.produtoId()), false, "preço persistido inválido");
                    total = total.add(preco.multiply(BigDecimal.valueOf(item.quantidade())));
                }
                Validacao.exigir(total.compareTo(o.totalProdutos()) == 0, "total persistido inconsistente");
                Validacao.exigir((total.compareTo(p.limiteProdutos) > 0) == (o.estado() == Ocorrencia.Estado.NAO_GERADA),
                        "estado incompatível com o limite do plano");
            }
            Validacao.exigir(o.pedidoId() == null || pedidos.add(o.pedidoId()), "pedido repetido no histórico");
            Validacao.exigir(p.ocorrencias.putIfAbsent(o.chave().data(), o) == null, "ocorrência duplicada no histórico");
        }
        p.estado = s.estado(); p.autorizadasDepoisDe = s.autorizadasDepoisDe(); p.ultimaAlteracao = s.ultimaAlteracao();
        return p;
    }

    public synchronized boolean pausar(Instant agora) {
        validarMomento(agora); exigirNaoCancelado();
        if (estado == Estado.PAUSADO) return false;
        estado = Estado.PAUSADO; ultimaAlteracao = agora; return true;
    }
    public synchronized boolean retomar(Instant agora) {
        validarMomento(agora); exigirNaoCancelado();
        if (estado == Estado.ATIVO) return false;
        estado = Estado.ATIVO; autorizadasDepoisDe = agora; ultimaAlteracao = agora; return true;
    }
    public synchronized boolean cancelar(Instant agora) {
        validarMomento(agora);
        if (estado == Estado.CANCELADO) return false;
        estado = Estado.CANCELADO; ultimaAlteracao = agora; return true;
    }

    /** Prazo definido nesta fatia: pulo estritamente antes do horário de geração. */
    public synchronized boolean pular(LocalDate data, Instant agora) {
        validarMomento(agora); exigirNaoCancelado();
        Instant momento = agenda.momentoDaGeracao(data);
        Ocorrencia anterior = ocorrencias.get(data);
        if (anterior != null && anterior.estado() == Ocorrencia.Estado.PULADA) return false;
        Validacao.exigir(anterior == null, "a ocorrência já foi processada; consulte o pedido ou motivo");
        Validacao.exigir(agora.isBefore(momento), "o prazo para pular a ocorrência terminou");
        ocorrencias.put(data, new Ocorrencia(new Ocorrencia.Chave(id, data), Ocorrencia.Estado.PULADA,
                agora, Map.of(), BigDecimal.ZERO, null, null));
        ultimaAlteracao = agora;
        return true;
    }

    /**
     * Preços vigentes são consultados pela aplicação, somente para produtos pagos.
     * Replay devolve a decisão original. Não publica mensagem nem baixa estoque.
     * Política explícita: processa a data local corrente, após o horário; não recupera dias passados.
     */
    public synchronized Ocorrencia avaliarOcorrencia(LocalDate data, Map<String, BigDecimal> precos,
            Instant agora) {
        Objects.requireNonNull(agora);
        Instant momento = agenda.momentoDaGeracao(data);
        Ocorrencia anterior = ocorrencias.get(data);
        if (anterior != null) return anterior;
        validarMomento(agora);
        Validacao.exigir(estado == Estado.ATIVO, "o plano não está ativo");
        Validacao.exigir(momento.isAfter(autorizadasDepoisDe), "a ocorrência antecede a confirmação ou retomada do plano");
        Validacao.exigir(data.equals(agora.atZone(agenda.fuso()).toLocalDate()),
                "somente ocorrências da data atual podem ser processadas");
        Validacao.exigir(!agora.isBefore(momento), "ainda não chegou o horário de geração");
        Validacao.exigir(precos != null, "informe os preços vigentes dos produtos");
        Map<String, BigDecimal> fotografia = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (ItemDoPlano item : itens) {
            BigDecimal preco = Validacao.dinheiro(precos.get(item.produtoId()), false,
                    "preço vigente inválido para o produto " + item.produtoId());
            fotografia.put(item.produtoId(), preco);
            total = total.add(preco.multiply(BigDecimal.valueOf(item.quantidade())));
        }
        boolean excedido = total.compareTo(limiteProdutos) > 0;
        Ocorrencia nova = new Ocorrencia(new Ocorrencia.Chave(id, data),
                excedido ? Ocorrencia.Estado.NAO_GERADA : Ocorrencia.Estado.AUTORIZADA,
                agora, fotografia, total, excedido ? "o valor dos produtos excede o limite do plano" : null, null);
        ocorrencias.put(data, nova); ultimaAlteracao = agora;
        return nova;
    }

    /**
     * Registra retorno da F4 para uma intenção já autorizada; aceita inclusive pedido recusado.
     * Pode chegar após pausa/cancelamento: a autorização anterior é preservada.
     * O adaptador da F4 deve garantir idempotência pela chave (planoId, data).
     */
    public synchronized Ocorrencia registrarPedido(LocalDate data, String pedidoId) {
        pedidoId = Validacao.texto(pedidoId, "informe o pedido gerado");
        Ocorrencia o = ocorrencias.get(data);
        Validacao.exigir(o != null, "ocorrência não encontrada");
        if (o.estado() == Ocorrencia.Estado.PEDIDO_REGISTRADO) {
            Validacao.exigir(o.pedidoId().equals(pedidoId), "a ocorrência já possui outro pedido");
            return o;
        }
        Validacao.exigir(o.estado() == Ocorrencia.Estado.AUTORIZADA, "a ocorrência não autoriza geração de pedido");
        final String pedido = pedidoId;
        Validacao.exigir(ocorrencias.values().stream().noneMatch(r -> pedido.equals(r.pedidoId())),
                "o pedido já pertence a outra ocorrência");
        Ocorrencia registrada = o.comPedido(pedidoId);
        ocorrencias.put(data, registrada);
        return registrada;
    }

    /** Consulta futura: não materializa ocorrências nem autoriza pedidos. */
    public synchronized List<Instant> proximasOcorrencias(Instant agora, int quantidade) {
        Objects.requireNonNull(agora);
        Validacao.exigir(quantidade > 0 && quantidade <= 366, "consulte de 1 a 366 ocorrências");
        if (estado != Estado.ATIVO) return List.of();
        Instant referencia = agora.isAfter(autorizadasDepoisDe) ? agora : autorizadasDepoisDe;
        LocalDate data = referencia.atZone(agenda.fuso()).toLocalDate();
        if (data.isBefore(agenda.inicio())) data = agenda.inicio();
        List<Instant> resultado = new ArrayList<>();
        while (resultado.size() < quantidade) {
            if (agenda.contem(data) && !ocorrencias.containsKey(data)) {
                Instant momento = agenda.momentoDaGeracao(data);
                if (!momento.isBefore(agora) && momento.isAfter(autorizadasDepoisDe)) resultado.add(momento);
            }
            if (resultado.size() < quantidade) data = data.plusDays(1);
        }
        return List.copyOf(resultado);
    }
    private void validarMomento(Instant agora) {
        Objects.requireNonNull(agora);
        Validacao.exigir(!agora.isBefore(ultimaAlteracao), "o momento não pode anteceder a última alteração do plano");
    }
    private void exigirNaoCancelado() {
        Validacao.exigir(estado != Estado.CANCELADO, "o plano está cancelado");
    }
    public String id() { return id; }
    public String clienteId() { return clienteId; }
    public String nome() { return nome; }
    public String enderecoId() { return enderecoId; }
    public List<ItemDoPlano> itens() { return itens; }
    public AgendaSemanal agenda() { return agenda; }
    public BigDecimal limiteProdutos() { return limiteProdutos; }
    public synchronized Estado estado() { return estado; }
    public synchronized List<Ocorrencia> historico() { return List.copyOf(ocorrencias.values()); }
    public synchronized List<Ocorrencia> autorizacoesPendentes() {
        return ocorrencias.values().stream().filter(o -> o.estado() == Ocorrencia.Estado.AUTORIZADA).toList();
    }
}
