package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.atendimento;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.Unidade;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "unidade")
public class UnidadeJpa {

    @Id
    private UUID id;

    @Column(nullable = false, columnDefinition = "text")
    private String nome;

    @Column(nullable = false, columnDefinition = "text")
    private String regiao;

    @ElementCollection
    @CollectionTable(name = "unidade_regiao_adicional", joinColumns = @JoinColumn(name = "unidade_id"))
    @Column(name = "regiao", nullable = false, columnDefinition = "text")
    private Set<String> regioesAdicionais = new HashSet<>();

    @Column(nullable = false, length = 11)
    private String telefone;

    @Column(nullable = false)
    private boolean ativa;

    @Column(name = "recebendo_pedidos", nullable = false)
    private boolean recebendoPedidos;

    @Column(name = "motivo_pausa", nullable = false, length = 200)
    private String motivoPausa;

    @Column(nullable = false)
    private boolean excluida;

    boolean excluida() {
        return excluida;
    }

    void excluir() {
        excluida = true;
        ativa = false;
        recebendoPedidos = false;
        motivoPausa = "";
    }

    protected UnidadeJpa() {
    }

    UnidadeJpa(Unidade unidade) {
        id = UUID.fromString(unidade.id());
        nome = unidade.nome();
        regiao = unidade.regiao();
        regioesAdicionais.addAll(unidade.regioesAdicionais());
        telefone = unidade.telefone();
        ativa = unidade.ativa();
        recebendoPedidos = unidade.disponivel();
        motivoPausa = unidade.motivoPausa();
    }

    Unidade paraDominio() {
        Unidade unidade = new Unidade(id.toString(), nome, regiao, telefone, List.copyOf(regioesAdicionais));
        if (!ativa) {
            unidade.desativar();
        } else if (!recebendoPedidos) {
            unidade.pausar(motivoPausa);
        }
        return unidade;
    }
}
