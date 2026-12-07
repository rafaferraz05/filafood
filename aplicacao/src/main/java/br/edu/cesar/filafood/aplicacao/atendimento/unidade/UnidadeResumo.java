package br.edu.cesar.filafood.aplicacao.atendimento.unidade;

import java.util.List;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.atendimento.Unidade;

public record UnidadeResumo(UUID id, String nome, String regiao, String telefone, boolean ativa,
        boolean disponivel, String motivoPausa, List<String> regioesAdicionais) {

    static UnidadeResumo de(Unidade unidade) {
        return new UnidadeResumo(UUID.fromString(unidade.id()), unidade.nome(), unidade.regiao(),
                unidade.telefone(), unidade.ativa(), unidade.disponivel(), unidade.motivoPausa(),
                unidade.regioesAdicionais());
    }
}
