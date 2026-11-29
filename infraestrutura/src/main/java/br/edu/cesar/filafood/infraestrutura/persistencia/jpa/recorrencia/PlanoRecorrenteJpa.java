package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.recorrencia;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "recorrencia_plano")
public class PlanoRecorrenteJpa {
    @Id @Column(length = 100) String id;
    @Version long versao;
    @Column(name = "cliente_id", nullable = false, length = 100) String clienteId;
    @Column(nullable = false, length = 200) String nome;
    @Column(name = "endereco_id", nullable = false, length = 100) String enderecoId;
    @Column(nullable = false) LocalDate inicio;
    @Column(nullable = false) LocalTime geracao;
    @Column(name = "janela_inicio", nullable = false) LocalTime janelaInicio;
    @Column(name = "janela_fim", nullable = false) LocalTime janelaFim;
    @Column(nullable = false, length = 100) String fuso;
    @Column(name = "limite_produtos", nullable = false, precision = 19, scale = 2) BigDecimal limiteProdutos;
    @Column(nullable = false, length = 20) String estado;
    @Column(name = "confirmado_em", nullable = false) Instant confirmadoEm;
    @Column(name = "autorizadas_depois_de", nullable = false) Instant autorizadasDepoisDe;
    @Column(name = "ultima_alteracao", nullable = false) Instant ultimaAlteracao;
    @ElementCollection
    @CollectionTable(name = "recorrencia_item", joinColumns = @JoinColumn(name = "plano_id"))
    @MapKeyColumn(name = "produto_id", length = 100)
    @Column(name = "quantidade", nullable = false)
    Map<String, Integer> itens = new TreeMap<>();
    @ElementCollection
    @CollectionTable(name = "recorrencia_dia", joinColumns = @JoinColumn(name = "plano_id"))
    @Column(name = "dia", nullable = false, length = 10)
    Set<String> dias = new HashSet<>();
    @OneToMany(mappedBy = "plano", cascade = CascadeType.ALL)
    List<OcorrenciaRecorrenteJpa> ocorrencias = new ArrayList<>();
    protected PlanoRecorrenteJpa() {}
}
