package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.fidelidade;

import jakarta.persistence.*;

@Entity @Table(name = "fidelidade_recompensa")
public class RecompensaJpa {
    @Id @Column(length = 100) String id;
    @Version long versao;
    @Column(nullable = false, length = 200) String nome;
    @Column(name = "produto_id", nullable = false, length = 100) String produtoId;
    @Column(nullable = false) int quantidade;
    @Column(name = "custo_pontos", nullable = false) long custo;
    @Column(nullable = false, length = 20) String estado;
    protected RecompensaJpa() {}
}
