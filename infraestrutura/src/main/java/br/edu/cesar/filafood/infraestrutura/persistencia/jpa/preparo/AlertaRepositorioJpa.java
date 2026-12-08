package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaRepositorio;

/** Implementação JPA da porta {@link AlertaRepositorio}. A constraint única por pedido é a última defesa. */
@Component
class AlertaRepositorioJpa implements AlertaRepositorio {

    private final AlertaAtrasoJpaRepository repositorio;
    private final PreparoMapper mapeador;

    AlertaRepositorioJpa(AlertaAtrasoJpaRepository repositorio, PreparoMapper mapeador) {
        this.repositorio = repositorio;
        this.mapeador = mapeador;
    }

    @Override
    public void salvar(AlertaDeAtraso alerta) {
        repositorio.save(mapeador.novaEntidade(alerta));
    }

    @Override
    public boolean existeParaPedido(String pedidoId) {
        return repositorio.existsByPedidoId(UUID.fromString(pedidoId));
    }

    @Override
    public List<AlertaDeAtraso> daUnidade(String unidadeId) {
        return repositorio.findByUnidadeIdOrderByRegistradoEmDesc(UUID.fromString(unidadeId)).stream()
                .map(mapeador::paraDominio).toList();
    }
}
