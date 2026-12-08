package br.edu.cesar.filafood.aplicacao.cupom;

import java.util.Optional;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.entrega.Coordenada;
import br.edu.cesar.filafood.dominio.entrega.zona.ZonaDeEntrega;
import br.edu.cesar.filafood.dominio.entrega.zona.ZonaDeEntregaRepositorio;

/**
 * Coordenada da região pelo centro da zona ativa de mesmo nome, em qualquer unidade da rede. Sem
 * geocodificação, é o ponto de referência do bairro; a zona do endereço continua sendo escolhida
 * entre as da unidade do pedido (F2 RN 3).
 */
public class CentroDaZonaDaRegiao implements CoordenadaDaRegiao {

    private final UnidadeRepositorioAplicacao unidades;
    private final ZonaDeEntregaRepositorio zonas;

    public CentroDaZonaDaRegiao(UnidadeRepositorioAplicacao unidades, ZonaDeEntregaRepositorio zonas) {
        this.unidades = unidades;
        this.zonas = zonas;
    }

    @Override
    public Optional<Coordenada> daRegiao(String regiao) {
        String nome = regiao == null ? "" : regiao.strip();
        if (nome.isEmpty()) {
            return Optional.empty();
        }
        return unidades.listar().stream()
                .flatMap(unidade -> zonas.daUnidade(unidade.id()).stream())
                .filter(ZonaDeEntrega::isAtiva)
                .filter(zona -> zona.nome().equalsIgnoreCase(nome))
                .map(ZonaDeEntrega::centro)
                .findFirst();
    }
}
