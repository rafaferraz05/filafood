package br.edu.cesar.filafood.aplicacao.retirada;

import java.util.Optional;

/** Porta de leitura: nome do cliente do pedido, para o atendente chamar a senha (F14 RN 2). */
public interface ClientesDosPedidos {

    Optional<String> nomeDoCliente(String pedidoId);
}
