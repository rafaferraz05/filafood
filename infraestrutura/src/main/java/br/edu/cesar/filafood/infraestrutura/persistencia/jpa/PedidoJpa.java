package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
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

    protected PedidoJpa() {
    }

    public PedidoJpa(UUID id, UUID unidadeId, String estado) {
        this.id = id;
        this.unidadeId = unidadeId;
        this.estado = estado;
    }

    PedidoJpa(Pedido pedido, BigDecimal valor) {
        this(UUID.fromString(pedido.id()), pedido.unidadeId().isEmpty() ? null : UUID.fromString(pedido.unidadeId()),
                pedido.estado().name());
        this.clienteId = UUID.fromString(pedido.clienteId());
        this.nomeCliente = pedido.nomeCliente();
        this.regiaoEntrega = pedido.regiao();
        this.motivoRecusa = pedido.motivoRecusa();
        this.endereco = pedido.endereco();
        this.valor = valor;
    }

    String nomeCliente() { return nomeCliente; }

    String regiaoEntrega() { return regiaoEntrega; }

    String motivoRecusa() { return motivoRecusa; }

    void registrarRecusaDePreparo(String motivo) {
        motivoRecusa = motivo;
        mudarEstado("RECUSADO");
    }

    public boolean doCliente() { return clienteId != null; }

    public void mudarEstado(String estado) {
        this.estado = estado;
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
