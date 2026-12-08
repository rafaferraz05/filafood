package br.edu.cesar.filafood.dominio.preparo.atraso;

import java.util.List;

/** Porta de persistência dos alertas de atraso. A unicidade por pedido também é garantida no banco. */
public interface AlertaRepositorio {

    void salvar(AlertaDeAtraso alerta);

    boolean existeParaPedido(String pedidoId);

    List<AlertaDeAtraso> daUnidade(String unidadeId);
}
