package br.edu.cesar.filafood.aplicacao.atendimento.pedido;

import java.util.Optional;

public interface BairroPorCep {
    Optional<String> buscar(String cep);
}
