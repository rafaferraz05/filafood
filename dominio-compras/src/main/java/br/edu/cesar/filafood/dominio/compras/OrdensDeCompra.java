package br.edu.cesar.filafood.dominio.compras;

import java.util.List;
import java.util.Optional;

/** Porta de repositório do agregado OrdemDeCompra (F7 RN 5 e RN 6). */
public interface OrdensDeCompra {

    Optional<OrdemDeCompra> porId(OrdemDeCompraId id);

    /** Ordens da unidade, da mais recente para a mais antiga. */
    List<OrdemDeCompra> daUnidade(String unidadeId);

    /** Há ordem enviada ou recebida parcialmente do fornecedor? Trava a desativação (RN 1). */
    boolean existeAbertaDoFornecedor(FornecedorId fornecedorId);

    void salvar(OrdemDeCompra ordem);
}
