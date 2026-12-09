package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.compras;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "ordem_compra")
public class OrdemCompraJpa {

    @Id
    private UUID id;

    @Column(name = "unidade_id", nullable = false)
    private UUID unidadeId;

    @Column(name = "fornecedor_id", nullable = false)
    private UUID fornecedorId;

    @Column(name = "estado", length = 30, nullable = false)
    private String estado;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @OneToMany(mappedBy = "ordem", cascade = CascadeType.ALL, orphanRemoval = true)
    @Fetch(FetchMode.SUBSELECT)
    private List<ItemOrdemCompraJpa> itens = new ArrayList<>();

    @OneToMany(mappedBy = "ordem", cascade = CascadeType.ALL)
    @OrderBy("em asc")
    @Fetch(FetchMode.SUBSELECT)
    private List<OrdemCompraTransicaoJpa> transicoes = new ArrayList<>();

    @OneToMany(mappedBy = "ordem", cascade = CascadeType.ALL)
    @OrderBy("registradoEm asc")
    @Fetch(FetchMode.SUBSELECT)
    private List<RecebimentoOrdemCompraJpa> recebimentos = new ArrayList<>();

    protected OrdemCompraJpa() {
    }

    public OrdemCompraJpa(UUID id, UUID unidadeId, UUID fornecedorId, String estado, Instant criadaEm) {
        this.id = id;
        this.unidadeId = unidadeId;
        this.fornecedorId = fornecedorId;
        this.estado = estado;
        this.criadaEm = criadaEm;
    }

    public UUID getId() { return id; }
    public UUID getUnidadeId() { return unidadeId; }
    public UUID getFornecedorId() { return fornecedorId; }
    public String getEstado() { return estado; }
    public Instant getCriadaEm() { return criadaEm; }
    public List<ItemOrdemCompraJpa> getItens() { return itens; }
    public List<OrdemCompraTransicaoJpa> getTransicoes() { return transicoes; }
    public List<RecebimentoOrdemCompraJpa> getRecebimentos() { return recebimentos; }

    void mudarEstado(String estado) {
        this.estado = estado;
    }

    /** Sincroniza os itens no lugar, pelo id, como o catálogo do fornecedor (chave única ordem + insumo). */
    void sincronizarItens(List<ItemOrdemCompraJpa> desejados) {
        Map<UUID, ItemOrdemCompraJpa> porId = desejados.stream()
                .collect(Collectors.toMap(ItemOrdemCompraJpa::getId, Function.identity()));
        itens.removeIf(atual -> !porId.containsKey(atual.getId()));
        Set<UUID> existentes = itens.stream().map(ItemOrdemCompraJpa::getId).collect(Collectors.toSet());
        for (ItemOrdemCompraJpa atual : itens) {
            ItemOrdemCompraJpa desejado = porId.get(atual.getId());
            atual.atualizar(desejado.getQuantidade(), desejado.getQuantidadeRecebida());
        }
        desejados.stream().filter(novo -> !existentes.contains(novo.getId())).forEach(itens::add);
    }

    /** Transições e recebimentos só crescem: inclui os que ainda não estão gravados. */
    void acrescentarHistorico(List<OrdemCompraTransicaoJpa> todasAsTransicoes,
            List<RecebimentoOrdemCompraJpa> todosOsRecebimentos) {
        Set<UUID> transicoesGravadas = transicoes.stream().map(OrdemCompraTransicaoJpa::getId)
                .collect(Collectors.toSet());
        todasAsTransicoes.stream().filter(t -> !transicoesGravadas.contains(t.getId())).forEach(transicoes::add);
        Set<UUID> recebimentosGravados = recebimentos.stream().map(RecebimentoOrdemCompraJpa::getId)
                .collect(Collectors.toSet());
        todosOsRecebimentos.stream().filter(r -> !recebimentosGravados.contains(r.getId())).forEach(recebimentos::add);
    }
}
