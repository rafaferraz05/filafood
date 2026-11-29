package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.fidelidade;

import jakarta.persistence.*;
import java.time.Instant;

/** Oferta congelada do resgate: nunca é recalculada a partir do catálogo atual. */
@Embeddable
public class ResgateValorJpa {
    @Column(name = "recompensa_id", nullable = false, length = 100) String recompensaId;
    @Column(nullable = false, length = 200) String nome;
    @Column(name = "produto_id", nullable = false, length = 100) String produtoId;
    @Column(nullable = false) int quantidade;
    @Column(name = "custo_pontos", nullable = false) long custo;
    @Column(nullable = false, length = 20) String estado;
    @Column(name = "confirmado_em", nullable = false) Instant confirmadoEm;
    @Column(name = "pedido_atual", length = 100) String pedidoAtual;
    protected ResgateValorJpa() {}
}
