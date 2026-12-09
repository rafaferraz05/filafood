package br.edu.cesar.filafood.dominio.retirada;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Dublê em memória da porta {@link RetiradaRepositorio}, só para os cenários BDD. */
class RetiradasEmMemoria implements RetiradaRepositorio {

    final List<Retirada> guardadas = new ArrayList<>();

    @Override
    public Optional<Retirada> porPedido(String pedidoId) {
        return guardadas.stream().filter(r -> r.getPedidoId().equals(pedidoId)).findFirst();
    }

    @Override
    public Optional<Retirada> porPedidoParaAlterar(String pedidoId) {
        return porPedido(pedidoId);
    }

    @Override
    public List<Retirada> aguardandoDaUnidade(String unidadeId) {
        return guardadas.stream()
                .filter(r -> r.getUnidadeId().equals(unidadeId)
                        && r.getEstado() == EstadoDaRetirada.AGUARDANDO_RETIRADA)
                .toList();
    }

    @Override
    public List<Retirada> aguardandoDaUnidadeParaAlterar(String unidadeId) {
        return aguardandoDaUnidade(unidadeId);
    }

    @Override
    public int ultimaSenhaDoDia(String unidadeId, LocalDate dia) {
        return guardadas.stream().filter(r -> r.getUnidadeId().equals(unidadeId) && r.getDia().equals(dia))
                .mapToInt(r -> r.getSenha().numero()).max().orElse(0);
    }

    @Override
    public void salvar(Retirada retirada) {
        if (!guardadas.contains(retirada)) {
            guardadas.add(retirada);
        }
    }
}
