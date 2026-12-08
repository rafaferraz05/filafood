package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Transição do pedido com data e hora (F10 RN 5), gravada a cada mudança de estado do registro
 * compartilhado. Append-only: a coleção só recebe transições novas.
 */
@Embeddable
public class TransicaoPedidoJpa {

    @Column(nullable = false)
    private UUID id;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(nullable = false)
    private Instant em;

    @Column(nullable = false, columnDefinition = "text")
    private String motivo;

    protected TransicaoPedidoJpa() {
    }

    TransicaoPedidoJpa(String estado, Instant em, String motivo) {
        this.id = UUID.randomUUID();
        this.estado = estado;
        this.em = em;
        this.motivo = motivo == null ? "" : motivo;
    }

    /** A mesma transição, com o motivo informado depois na mesma operação (cancelamento com devolução). */
    TransicaoPedidoJpa comMotivo(String novoMotivo) {
        TransicaoPedidoJpa copia = new TransicaoPedidoJpa(estado, em, novoMotivo);
        copia.id = id;
        return copia;
    }

    public String estado() {
        return estado;
    }

    public Instant em() {
        return em;
    }

    public String motivo() {
        return motivo;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof TransicaoPedidoJpa transicao && Objects.equals(id, transicao.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
