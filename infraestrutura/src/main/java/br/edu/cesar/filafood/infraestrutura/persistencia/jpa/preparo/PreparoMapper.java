package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.preparo;

import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.fila.Destino;
import br.edu.cesar.filafood.dominio.preparo.fila.EstadoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.ItemDePreparo;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.ItemPreparoJpa;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.PedidoJpa;

/** Mapeamento explícito entre o domínio da F11 e as entidades JPA. */
@Component
public class PreparoMapper {

    public EstacaoDePreparo paraDominio(EstacaoPreparoJpa entidade) {
        return EstacaoDePreparo.reconstituir(new EstacaoId(entidade.id()), entidade.unidadeId().toString(),
                entidade.nome(), entidade.capacidade(), "ATIVA".equals(entidade.estado()));
    }

    public void atualizar(EstacaoPreparoJpa entidade, EstacaoDePreparo estacao) {
        entidade.atualizar(estacao.nome(), estacao.capacidade(), estacao.isAtiva() ? "ATIVA" : "INATIVA");
    }

    public ConfiguracaoDePreparo paraDominio(ConfiguracaoPreparoJpa entidade) {
        return new ConfiguracaoDePreparo(entidade.unidadeId().toString(), entidade.produtoId().toString(),
                new EstacaoId(entidade.estacaoId()), entidade.tempoMinutos());
    }

    public AlertaDeAtraso paraDominio(AlertaAtrasoJpa entidade) {
        return new AlertaDeAtraso(entidade.id(), entidade.pedidoId().toString(), entidade.unidadeId().toString(),
                entidade.registradoEm(), entidade.atrasoMinutos(),
                entidade.estacaoId() == null ? null : new EstacaoId(entidade.estacaoId()), entidade.nomeEstacao(),
                entidade.cargaMinutos());
    }

    public AlertaAtrasoJpa novaEntidade(AlertaDeAtraso alerta) {
        return new AlertaAtrasoJpa(alerta.id(), UUID.fromString(alerta.pedidoId()), UUID.fromString(alerta.unidadeId()),
                alerta.registradoEm(), Math.toIntExact(alerta.atrasoMinutos()),
                alerta.estacaoDeMaiorCarga() == null ? null : alerta.estacaoDeMaiorCarga().valor(),
                alerta.nomeDaEstacao(), alerta.cargaMinutos());
    }

    /**
     * O pedido como a cozinha o vê. O estado e as horas de recebimento, início e conclusão vêm do
     * registro compartilhado e do histórico de transições, que os outros fluxos também escrevem.
     */
    public PedidoNaCozinha paraDominio(PedidoJpa pedido) {
        var itens = pedido.itensDePreparo().stream().map(item -> ItemDePreparo.reconstituir(item.id(),
                item.produtoId().toString(), item.nome(), item.quantidade(), new EstacaoId(item.estacaoId()),
                item.nomeEstacao(), item.tempoUnitarioMinutos(), item.prontoEm())).toList();
        return PedidoNaCozinha.reconstituir(pedido.id().toString(), pedido.unidadeId().toString(),
                "RETIRADA".equals(pedido.modalidade()) ? Destino.RETIRADA : Destino.ENTREGA,
                pedido.entrouEm("ENVIADO").orElse(pedido.criadoEm()), pedido.prazoPrometido(), itens,
                estado(pedido.estado()), pedido.entrouEm("EM_PREPARO").orElse(null),
                pedido.entrouEm("CONCLUIDO").orElse(null), pedido.motivo());
    }

    public ItemPreparoJpa paraJpa(ItemDePreparo item, int posicao) {
        return new ItemPreparoJpa(item.id(), UUID.fromString(item.produtoId()), item.nome(), item.quantidade(),
                item.estacaoId().valor(), item.nomeDaEstacao(), item.tempoUnitarioMinutos(), posicao,
                item.prontoEm().orElse(null));
    }

    private static EstadoNaCozinha estado(String estado) {
        return switch (estado) {
            case "EM_PREPARO" -> EstadoNaCozinha.EM_PREPARO;
            case "CONCLUIDO" -> EstadoNaCozinha.CONCLUIDO;
            case "RECUSADO" -> EstadoNaCozinha.RECUSADO;
            case "CANCELADO" -> EstadoNaCozinha.CANCELADO;
            default -> EstadoNaCozinha.ENVIADO;
        };
    }
}
