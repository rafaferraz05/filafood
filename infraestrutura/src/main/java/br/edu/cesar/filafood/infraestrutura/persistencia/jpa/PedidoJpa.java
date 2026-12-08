package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/** Registro compartilhado pelo histórico do cliente, preparo e entrega. */
@Entity
@Table(name = "pedido")
public class PedidoJpa {

    @Id
    private UUID id;

    @Column(name = "unidade_id")
    private UUID unidadeId;

    @Column(name = "cliente_id")
    private UUID clienteId;

    @Column(name = "nome_cliente", columnDefinition = "text")
    private String nomeCliente;

    @Column(name = "regiao_entrega", columnDefinition = "text")
    private String regiaoEntrega;

    @Column(name = "motivo_recusa", columnDefinition = "text")
    private String motivoRecusa;

    @Column(name = "criado_em", insertable = false, updatable = false)
    private Instant criadoEm;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "endereco_latitude", precision = 9, scale = 6)
    private BigDecimal enderecoLatitude;

    @Column(name = "endereco_longitude", precision = 9, scale = 6)
    private BigDecimal enderecoLongitude;

    @Column(length = 255)
    private String endereco;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemPedidoJpa> itens = new ArrayList<>();

    // F10: modalidade, valores e cupom gravados no envio (RN 2 e RN 4).
    @Column(nullable = false, length = 20)
    private String modalidade = "ENTREGA";

    @Column(precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 12, scale = 2)
    private BigDecimal desconto;

    @Column(name = "taxa_estimada", precision = 12, scale = 2)
    private BigDecimal taxaEstimada;

    @Column(precision = 12, scale = 2)
    private BigDecimal total;

    @Column(name = "cupom_codigo", length = 30)
    private String cupomCodigo;

    // F10 RN 5: toda mudança de estado do registro compartilhado grava a transição com data e hora.
    @ElementCollection
    @CollectionTable(name = "pedido_transicao", joinColumns = @JoinColumn(name = "pedido_id"))
    private Set<TransicaoPedidoJpa> transicoes = new HashSet<>();

    // F11: prazo prometido gravado na chegada (RN 3) e itens de preparo por estação (RN 5).
    @Column(name = "prazo_prometido")
    private Instant prazoPrometido;

    @ElementCollection
    @CollectionTable(name = "item_preparo", joinColumns = @JoinColumn(name = "pedido_id"))
    private Set<ItemPreparoJpa> itensDePreparo = new HashSet<>();

    protected PedidoJpa() {
    }

    public PedidoJpa(UUID id, UUID unidadeId, String estado) {
        this.id = id;
        this.unidadeId = unidadeId;
        this.estado = estado;
        registrarTransicao(estado, "");
    }

    PedidoJpa(Pedido pedido, BigDecimal valor) {
        this(UUID.fromString(pedido.id()), pedido.unidadeId().isEmpty() ? null : UUID.fromString(pedido.unidadeId()),
                pedido.estado().name());
        this.clienteId = UUID.fromString(pedido.clienteId());
        this.nomeCliente = pedido.nomeCliente();
        this.regiaoEntrega = pedido.regiao();
        this.motivoRecusa = pedido.motivoRecusa();
        this.endereco = pedido.endereco().isBlank() ? null : pedido.endereco();
        this.modalidade = pedido.retirada() ? "RETIRADA" : "ENTREGA";
        this.valor = valor;
        this.transicoes.clear();
        registrarTransicao(this.estado, this.motivoRecusa);
    }

    String nomeCliente() { return nomeCliente; }

    String regiaoEntrega() { return regiaoEntrega; }

    String motivoRecusa() { return motivoRecusa; }

    void registrarRecusaDePreparo(String motivo) {
        motivoRecusa = motivo;
        mudarEstado("RECUSADO", motivo);
    }

    public boolean doCliente() { return clienteId != null; }

    public void mudarEstado(String estado) {
        mudarEstado(estado, "");
    }

    /** Muda o estado e grava a transição com a data e a hora e o motivo, quando houver (F10 RN 5). */
    public void mudarEstado(String estado, String motivo) {
        if (estado.equals(this.estado)) {
            return;
        }
        this.estado = estado;
        registrarTransicao(estado, motivo);
    }

    /** Põe o motivo na última transição para o estado, gravada nesta mesma operação. */
    public void motivarTransicao(String estado, String motivo) {
        transicoes.stream().filter(transicao -> transicao.estado().equals(estado))
                .max(Comparator.comparing(TransicaoPedidoJpa::em)).ifPresent(transicao -> {
                    transicoes.remove(transicao);
                    transicoes.add(transicao.comMotivo(motivo));
                });
    }

    private void registrarTransicao(String estado, String motivo) {
        if (estado != null && !"RASCUNHO".equals(estado)) {
            transicoes.add(new TransicaoPedidoJpa(estado, Instant.now(), motivo));
        }
    }

    /** Valores do pedido com cupom (F10 RN 4); a coluna valor guarda o valor do pedido, com desconto. */
    public void registrarValores(String modalidade, BigDecimal subtotal, BigDecimal desconto, BigDecimal valorDoPedido,
            BigDecimal taxaEstimada, BigDecimal total, String cupomCodigo) {
        this.modalidade = modalidade;
        this.subtotal = subtotal;
        this.desconto = desconto;
        this.valor = valorDoPedido;
        this.taxaEstimada = taxaEstimada;
        this.total = total;
        this.cupomCodigo = cupomCodigo;
    }

    /** Coordenada da região de entrega, que a F2 usa para a taxa e o despacho. */
    public void localizarEntrega(BigDecimal latitude, BigDecimal longitude) {
        this.enderecoLatitude = latitude;
        this.enderecoLongitude = longitude;
    }

    /** Prazo prometido e itens de preparo gravados na chegada à cozinha (F11 RN 3). */
    public void receberNaCozinha(Instant prazo, List<ItemPreparoJpa> itens) {
        this.prazoPrometido = prazo;
        this.itensDePreparo.clear();
        this.itensDePreparo.addAll(itens);
    }

    /** Substitui o item de preparo pela versão marcada pronta (F11 RN 5). */
    public void atualizarItemDePreparo(ItemPreparoJpa item) {
        itensDePreparo.remove(item);
        itensDePreparo.add(item);
    }

    public String modalidade() { return modalidade; }

    public BigDecimal subtotal() { return subtotal; }

    public BigDecimal desconto() { return desconto; }

    public BigDecimal taxaEstimada() { return taxaEstimada; }

    public BigDecimal total() { return total; }

    public String cupomCodigo() { return cupomCodigo; }

    public Instant prazoPrometido() { return prazoPrometido; }

    public UUID clienteId() { return clienteId; }

    public Instant criadoEm() { return criadoEm; }

    public String motivo() { return motivoRecusa == null ? "" : motivoRecusa; }

    public List<TransicaoPedidoJpa> transicoes() {
        return transicoes.stream().sorted(Comparator.comparing(TransicaoPedidoJpa::em)).toList();
    }

    /** Hora em que o pedido entrou no estado, pela primeira transição gravada para ele. */
    public Optional<Instant> entrouEm(String estado) {
        return transicoes.stream().filter(t -> t.estado().equals(estado)).map(TransicaoPedidoJpa::em)
                .min(Comparator.naturalOrder());
    }

    public List<ItemPreparoJpa> itensDePreparo() {
        return itensDePreparo.stream().sorted(Comparator.comparingInt(ItemPreparoJpa::posicao)).toList();
    }

    public UUID id() {
        return id;
    }

    public UUID unidadeId() {
        return unidadeId;
    }

    public String estado() {
        return estado;
    }

    public BigDecimal valor() {
        return valor;
    }

    public BigDecimal enderecoLatitude() {
        return enderecoLatitude;
    }

    public BigDecimal enderecoLongitude() {
        return enderecoLongitude;
    }

    public String endereco() {
        return endereco;
    }

    public List<ItemPedidoJpa> itens() {
        return itens;
    }
}
