package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.atendimento;

import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.Funcionario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "funcionario")
public class FuncionarioJpa {

    @Id
    private UUID id;

    @Column(name = "unidade_id", nullable = false, updatable = false)
    private UUID unidadeId;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, length = 20)
    private String funcao;

    @Column(nullable = false, length = 11)
    private String telefone;

    @Column(nullable = false)
    private boolean ativo;

    @Column(nullable = false)
    private boolean excluido;

    void excluir() {
        excluido = true;
        ativo = false;
    }

    protected FuncionarioJpa() {
    }

    FuncionarioJpa(Funcionario funcionario) {
        id = UUID.fromString(funcionario.id());
        unidadeId = UUID.fromString(funcionario.unidadeId());
        nome = funcionario.nome();
        funcao = funcionario.funcao();
        telefone = funcionario.telefone();
        ativo = funcionario.ativo();
    }

    Funcionario paraDominio() {
        Funcionario funcionario = new Funcionario(id.toString(), unidadeId.toString(), nome, funcao, telefone);
        if (!ativo) {
            funcionario.desativar();
        }
        return funcionario;
    }
}
