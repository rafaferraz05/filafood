package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.fidelidade;

import br.edu.cesar.filafood.dominio.fidelidade.*;
import java.util.*;

public final class FidelidadeMapper {
    private FidelidadeMapper() {}
    public static ContaDeFidelidade paraDominio(ContaDeFidelidadeJpa j) {
        Map<String, Resgate> resgates = new TreeMap<>();
        j.resgates.forEach((id, r) -> resgates.put(id, new Resgate(id,
                new OfertaDaRecompensa(r.recompensaId, r.nome, r.produtoId, r.quantidade, r.custo),
                Resgate.Estado.valueOf(r.estado), r.confirmadoEm, r.pedidoAtual)));
        var movimentos = j.extrato.stream().map(m -> new MovimentacaoDePontos(
                MovimentacaoDePontos.Tipo.valueOf(m.tipo), m.origem, m.pontos, m.dataHora)).toList();
        return ContaDeFidelidade.reconstituir(new EstadoPersistidoDaConta(j.clienteId, j.saldo,
                j.entregas, resgates, j.vinculos, movimentos));
    }
    public static ContaDeFidelidadeJpa paraJpa(ContaDeFidelidade c) {
        var j = new ContaDeFidelidadeJpa(); j.clienteId = c.clienteId(); atualizar(j, c); return j;
    }
    public static void atualizar(ContaDeFidelidadeJpa j, ContaDeFidelidade c) {
        var s = c.estadoPersistido();
        if (!j.clienteId.equals(s.clienteId())) throw new IllegalArgumentException("cliente divergente");
        if (j.extrato.size() > s.extrato().size()) throw new IllegalArgumentException("o extrato não pode ser reduzido");
        j.saldo = s.saldo(); j.entregas.putAll(s.entregasCreditadas()); j.vinculos.putAll(s.historicoDeVinculos());
        s.resgates().forEach((id, r) -> {
            var destino = j.resgates.get(id);
            if (destino == null) {
                destino = new ResgateValorJpa(); var o = r.oferta();
                destino.recompensaId = o.recompensaId(); destino.nome = o.nome(); destino.produtoId = o.produtoId();
                destino.quantidade = o.quantidade(); destino.custo = o.custoEmPontos(); destino.confirmadoEm = r.confirmadoEm();
                j.resgates.put(id, destino);
            }
            destino.estado = r.estado().name(); destino.pedidoAtual = r.pedidoId();
        });
        for (int i = j.extrato.size(); i < s.extrato().size(); i++) {
            var m = s.extrato().get(i); var valor = new MovimentacaoValorJpa();
            valor.tipo = m.tipo().name(); valor.origem = m.origem(); valor.pontos = m.pontos(); valor.dataHora = m.dataHora();
            j.extrato.add(valor);
        }
    }
    public static Recompensa paraDominio(RecompensaJpa j) {
        return Recompensa.reconstituir(new EstadoPersistidoDaRecompensa(
                new OfertaDaRecompensa(j.id, j.nome, j.produtoId, j.quantidade, j.custo), Recompensa.Estado.valueOf(j.estado)));
    }
    public static RecompensaJpa paraJpa(Recompensa r) {
        var j = new RecompensaJpa(); j.id = r.oferta().recompensaId(); atualizar(j, r); return j;
    }
    public static void atualizar(RecompensaJpa j, Recompensa r) {
        var s = r.estadoPersistido(); var o = s.oferta();
        if (!j.id.equals(o.recompensaId())) throw new IllegalArgumentException("recompensa divergente");
        j.nome = o.nome(); j.produtoId = o.produtoId(); j.quantidade = o.quantidade(); j.custo = o.custoEmPontos(); j.estado = s.estado().name();
    }
}
