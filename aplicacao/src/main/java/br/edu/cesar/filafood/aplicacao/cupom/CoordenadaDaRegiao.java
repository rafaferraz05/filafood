package br.edu.cesar.filafood.aplicacao.cupom;

import java.util.Optional;

import br.edu.cesar.filafood.dominio.entrega.Coordenada;

/**
 * Coordenada de referência da região de entrega. O projeto não geocodifica o endereço: a região do
 * pedido (o bairro da F4) é localizada pelo centro da zona de entrega de mesmo nome, e é dela que a
 * zona do endereço e a taxa estimada são calculadas.
 */
public interface CoordenadaDaRegiao {

    Optional<Coordenada> daRegiao(String regiao);
}
