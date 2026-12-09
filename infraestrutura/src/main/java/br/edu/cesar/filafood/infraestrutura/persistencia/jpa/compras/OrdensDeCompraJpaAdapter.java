package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.compras;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.compras.EstadoDaOrdem;
import br.edu.cesar.filafood.dominio.compras.FornecedorId;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompra;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompraId;
import br.edu.cesar.filafood.dominio.compras.OrdensDeCompra;

/**
 * Implementação JPA da porta {@link OrdensDeCompra} (F7 RN 5 e RN 6). {@link #porId} é a leitura dos
 * casos de uso que alteram a ordem e bloqueia a linha: dois recebimentos do mesmo item não passam juntos
 * do pendente.
 */
@Component
public class OrdensDeCompraJpaAdapter implements OrdensDeCompra {

    private static final List<String> ABERTAS = Arrays.stream(EstadoDaOrdem.values())
            .filter(EstadoDaOrdem::aberta).map(Enum::name).toList();

    private final OrdemCompraJpaRepository repositorio;

    public OrdensDeCompraJpaAdapter(OrdemCompraJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<OrdemDeCompra> porId(OrdemDeCompraId id) {
        return repositorio.findParaAlterarById(id.valor()).map(OrdemCompraMapper::paraDominio);
    }

    @Override
    public List<OrdemDeCompra> daUnidade(String unidadeId) {
        return repositorio.findByUnidadeIdOrderByCriadaEmDesc(UUID.fromString(unidadeId)).stream()
                .map(OrdemCompraMapper::paraDominio)
                .toList();
    }

    @Override
    public boolean existeAbertaDoFornecedor(FornecedorId fornecedorId) {
        return repositorio.existsByFornecedorIdAndEstadoIn(fornecedorId.valor(), ABERTAS);
    }

    @Override
    public void salvar(OrdemDeCompra ordem) {
        repositorio.findById(ordem.id().valor()).ifPresentOrElse(
                existente -> {
                    OrdemCompraMapper.atualizar(existente, ordem);
                    repositorio.save(existente);
                },
                () -> repositorio.save(OrdemCompraMapper.paraJpa(ordem)));
    }
}
