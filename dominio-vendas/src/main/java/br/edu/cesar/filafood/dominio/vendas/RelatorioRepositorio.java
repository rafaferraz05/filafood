package br.edu.cesar.filafood.dominio.vendas;

import java.util.List;
import java.util.Optional;

/** Porta de saída do agregado RelatorioDeVendas. O adaptador JPA vive na infraestrutura. */
public interface RelatorioRepositorio {

    Optional<RelatorioDeVendas> porId(RelatorioId id);

    /** Do mais recente para o mais antigo. */
    List<RelatorioDeVendas> daUnidade(String unidadeId);

    /** Sem diferenciar maiúsculas de minúsculas. */
    boolean existeComNome(String unidadeId, String nome);

    void salvar(RelatorioDeVendas relatorio);

    void excluir(RelatorioId id);
}
