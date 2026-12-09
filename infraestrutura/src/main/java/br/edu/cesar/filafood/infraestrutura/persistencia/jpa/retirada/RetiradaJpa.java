package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.retirada;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.retirada.EstadoDaRetirada;
import br.edu.cesar.filafood.dominio.retirada.Retirada;
import br.edu.cesar.filafood.dominio.retirada.RetiradaId;
import br.edu.cesar.filafood.dominio.retirada.Senha;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Retirada do pedido com senha (F14). Senha única por unidade e dia, garantida pelo banco. */
@Entity
@Table(name = "retirada")
public class RetiradaJpa {

    @Id
    @Column(length = 100)
    private String id;

    @Column(name = "pedido_id", nullable = false, length = 100, updatable = false)
    private String pedidoId;

    @Column(name = "unidade_id", nullable = false, length = 100, updatable = false)
    private String unidadeId;

    @Column(nullable = false, updatable = false)
    private LocalDate dia;

    @Column(nullable = false, updatable = false)
    private int senha;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(name = "concluido_em")
    private Instant concluidoEm;

    @Column(name = "retirado_em")
    private Instant retiradoEm;

    @Column(name = "removida_em")
    private Instant removidaEm;

    @Column(name = "funcionario_id", length = 100)
    private String funcionarioId;

    protected RetiradaJpa() {
    }

    RetiradaJpa(Retirada retirada) {
        id = retirada.getId().toString();
        pedidoId = retirada.getPedidoId();
        unidadeId = retirada.getUnidadeId();
        dia = retirada.getDia();
        senha = retirada.getSenha().numero();
        atualizar(retirada);
    }

    void atualizar(Retirada retirada) {
        estado = retirada.getEstado().name();
        concluidoEm = retirada.getConcluidoEm();
        retiradoEm = retirada.getRetiradoEm();
        removidaEm = retirada.getRemovidaEm();
        funcionarioId = retirada.getFuncionarioId();
    }

    Retirada paraDominio() {
        return Retirada.reconstituir(new RetiradaId(UUID.fromString(id)), pedidoId, unidadeId, dia,
                new Senha(senha), EstadoDaRetirada.valueOf(estado), concluidoEm, retiradoEm, removidaEm,
                funcionarioId);
    }
}
