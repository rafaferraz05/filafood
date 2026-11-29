package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.fidelidade;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;

@Entity @Table(name = "fidelidade_conta")
public class ContaDeFidelidadeJpa {
    @Id @Column(name = "cliente_id", length = 100) String clienteId;
    @Version long versao;
    @Column(nullable = false) long saldo;
    @ElementCollection
    @CollectionTable(name = "fidelidade_credito", joinColumns = @JoinColumn(name = "cliente_id"))
    @MapKeyColumn(name = "pedido_id", length = 100)
    @Column(name = "valor_produtos", nullable = false, columnDefinition = "numeric")
    Map<String, BigDecimal> entregas = new TreeMap<>();
    @ElementCollection
    @CollectionTable(name = "fidelidade_resgate", joinColumns = @JoinColumn(name = "cliente_id"))
    @MapKeyColumn(name = "resgate_id", length = 100)
    Map<String, ResgateValorJpa> resgates = new TreeMap<>();
    @ElementCollection
    @CollectionTable(name = "fidelidade_vinculo", joinColumns = @JoinColumn(name = "cliente_id"))
    @MapKeyColumn(name = "pedido_id", length = 100)
    @Column(name = "resgate_id", nullable = false, length = 100)
    Map<String, String> vinculos = new TreeMap<>();
    @ElementCollection
    @CollectionTable(name = "fidelidade_movimentacao", joinColumns = @JoinColumn(name = "cliente_id"))
    @OrderColumn(name = "sequencia")
    List<MovimentacaoValorJpa> extrato = new ArrayList<>();
    protected ContaDeFidelidadeJpa() {}
}
