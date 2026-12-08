package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.cupom;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Entidade JPA do cupom (F10 RN 1), com as unidades onde vale. */
@Entity
@Table(name = "cupom")
public class CupomJpa {

    @Id
    private UUID id;

    @Column(nullable = false, length = 30)
    private String codigo;

    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDate inicio;

    @Column(nullable = false)
    private LocalDate fim;

    @Column(name = "valor_minimo", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorMinimo;

    @Column(name = "limite_total", nullable = false)
    private int limiteTotal;

    @Column(name = "limite_por_cliente", nullable = false)
    private int limitePorCliente;

    @Column(name = "desconto_maximo", precision = 12, scale = 2)
    private BigDecimal descontoMaximo;

    @Column(name = "somente_primeiro_pedido", nullable = false)
    private boolean somentePrimeiroPedido;

    @Column(nullable = false, length = 20)
    private String estado;

    @Version
    private long versao;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "cupom_unidade", joinColumns = @JoinColumn(name = "cupom_id"))
    @Column(name = "unidade_id", nullable = false)
    private Set<UUID> unidades = new HashSet<>();

    protected CupomJpa() {
    }

    CupomJpa(UUID id) {
        this.id = id;
    }

    void atualizar(String codigo, String tipo, BigDecimal valor, LocalDate inicio, LocalDate fim,
            BigDecimal valorMinimo, int limiteTotal, int limitePorCliente, BigDecimal descontoMaximo,
            boolean somentePrimeiroPedido, String estado, Set<UUID> unidades) {
        this.codigo = codigo;
        this.tipo = tipo;
        this.valor = valor;
        this.inicio = inicio;
        this.fim = fim;
        this.valorMinimo = valorMinimo;
        this.limiteTotal = limiteTotal;
        this.limitePorCliente = limitePorCliente;
        this.descontoMaximo = descontoMaximo;
        this.somentePrimeiroPedido = somentePrimeiroPedido;
        this.estado = estado;
        this.unidades.retainAll(unidades);
        this.unidades.addAll(unidades);
    }

    UUID id() {
        return id;
    }

    String codigo() {
        return codigo;
    }

    String tipo() {
        return tipo;
    }

    BigDecimal valor() {
        return valor;
    }

    LocalDate inicio() {
        return inicio;
    }

    LocalDate fim() {
        return fim;
    }

    BigDecimal valorMinimo() {
        return valorMinimo;
    }

    int limiteTotal() {
        return limiteTotal;
    }

    int limitePorCliente() {
        return limitePorCliente;
    }

    BigDecimal descontoMaximo() {
        return descontoMaximo;
    }

    boolean somentePrimeiroPedido() {
        return somentePrimeiroPedido;
    }

    String estado() {
        return estado;
    }

    Set<UUID> unidades() {
        return unidades;
    }
}
