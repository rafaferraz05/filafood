package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.recorrencia;

import br.edu.cesar.filafood.dominio.recorrencia.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class PlanoRecorrenteMapper {
    private PlanoRecorrenteMapper() {}
    public static PlanoRecorrente paraDominio(PlanoRecorrenteJpa j) {
        var agenda = new AgendaSemanal(j.dias.stream().map(DayOfWeek::valueOf).collect(Collectors.toSet()),
                j.inicio, j.geracao, j.janelaInicio, j.janelaFim, ZoneId.of(j.fuso));
        var itens = j.itens.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> new ItemDoPlano(e.getKey(), e.getValue())).toList();
        var ocorrencias = j.ocorrencias.stream().map(o -> new Ocorrencia(
                new Ocorrencia.Chave(j.id, o.id.data), Ocorrencia.Estado.valueOf(o.estado),
                o.registradaEm, o.precos, o.totalProdutos, o.motivo, o.pedidoId)).toList();
        return PlanoRecorrente.reconstituir(new EstadoPersistidoDoPlano(j.id, j.clienteId, j.nome, j.enderecoId,
                itens, agenda, j.limiteProdutos, PlanoRecorrente.Estado.valueOf(j.estado), j.confirmadoEm,
                j.autorizadasDepoisDe, j.ultimaAlteracao, ocorrencias));
    }
    public static PlanoRecorrenteJpa paraJpa(PlanoRecorrente p) {
        var j = new PlanoRecorrenteJpa(); var s = p.estadoPersistido();
        j.id = s.id(); j.clienteId = s.clienteId(); j.nome = s.nome(); j.enderecoId = s.enderecoId();
        j.inicio = s.agenda().inicio(); j.geracao = s.agenda().geracao();
        j.janelaInicio = s.agenda().janelaInicio(); j.janelaFim = s.agenda().janelaFim(); j.fuso = s.agenda().fuso().getId();
        j.limiteProdutos = s.limiteProdutos(); j.confirmadoEm = s.confirmadoEm();
        s.itens().forEach(i -> j.itens.put(i.produtoId(), i.quantidade()));
        s.agenda().dias().forEach(d -> j.dias.add(d.name()));
        atualizar(j, p); return j;
    }
    /** Preserva entidades existentes: não apaga/reinsere histórico nem suas chaves únicas. */
    public static void atualizar(PlanoRecorrenteJpa j, PlanoRecorrente p) {
        var s = p.estadoPersistido();
        if (!j.id.equals(s.id()) || !j.clienteId.equals(s.clienteId())) throw new IllegalArgumentException("identidade do plano divergente");
        j.estado = s.estado().name(); j.autorizadasDepoisDe = s.autorizadasDepoisDe(); j.ultimaAlteracao = s.ultimaAlteracao();
        var existentes = j.ocorrencias.stream().collect(Collectors.toMap(o -> o.id.data, o -> o));
        for (var o : s.ocorrencias()) {
            var destino = existentes.get(o.chave().data());
            if (destino == null) {
                destino = new OcorrenciaRecorrenteJpa();
                destino.id = new OcorrenciaRecorrenteJpa.Id(j.id, o.chave().data());
                destino.plano = j; destino.precos.putAll(o.precosUnitarios());
                j.ocorrencias.add(destino);
            }
            destino.estado = o.estado().name(); destino.registradaEm = o.registradaEm();
            destino.totalProdutos = o.totalProdutos(); destino.motivo = o.motivo(); destino.pedidoId = o.pedidoId();
        }
    }
}
