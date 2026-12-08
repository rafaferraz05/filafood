package br.edu.cesar.filafood.dominio.preparo.suporte;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaRepositorio;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoRepositorio;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoDePreparo;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoId;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoRepositorio;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;

/** Dublês das portas da cozinha para os cenários, um por porta, no mesmo arquivo por serem pequenos. */
public final class CozinhaEmMemoria {

    private CozinhaEmMemoria() {
    }

    public static class Estacoes implements EstacaoRepositorio {

        private final Map<EstacaoId, EstacaoDePreparo> estacoes = new LinkedHashMap<>();

        @Override
        public void salvar(EstacaoDePreparo estacao) {
            estacoes.put(estacao.id(), estacao);
        }

        @Override
        public Optional<EstacaoDePreparo> porId(EstacaoId id) {
            return Optional.ofNullable(estacoes.get(id));
        }

        @Override
        public Optional<EstacaoDePreparo> porNome(String unidadeId, String nome) {
            return estacoes.values().stream().filter(e -> e.unidadeId().equals(unidadeId))
                    .filter(e -> e.nome().equalsIgnoreCase(nome.strip())).findFirst();
        }

        @Override
        public List<EstacaoDePreparo> daUnidade(String unidadeId) {
            return estacoes.values().stream().filter(e -> e.unidadeId().equals(unidadeId)).toList();
        }
    }

    public static class Configuracoes implements ConfiguracaoRepositorio {

        private final Map<String, ConfiguracaoDePreparo> configuracoes = new LinkedHashMap<>();

        @Override
        public void salvar(ConfiguracaoDePreparo configuracao) {
            configuracoes.put(configuracao.unidadeId() + "|" + configuracao.produtoId(), configuracao);
        }

        @Override
        public Optional<ConfiguracaoDePreparo> doProduto(String unidadeId, String produtoId) {
            return Optional.ofNullable(configuracoes.get(unidadeId + "|" + produtoId));
        }

        @Override
        public List<ConfiguracaoDePreparo> daUnidade(String unidadeId) {
            return configuracoes.values().stream().filter(c -> c.unidadeId().equals(unidadeId)).toList();
        }
    }

    public static class Pedidos implements PedidoNaCozinhaRepositorio {

        private final Map<String, PedidoNaCozinha> pedidos = new LinkedHashMap<>();

        @Override
        public void salvar(PedidoNaCozinha pedido) {
            pedidos.put(pedido.pedidoId(), pedido);
        }

        @Override
        public Optional<PedidoNaCozinha> porId(String pedidoId) {
            return Optional.ofNullable(pedidos.get(pedidoId));
        }

        @Override
        public List<PedidoNaCozinha> abertosDaUnidade(String unidadeId) {
            return pedidos.values().stream().filter(p -> p.unidadeId().equals(unidadeId))
                    .filter(p -> p.estado().isAberto()).toList();
        }

        @Override
        public List<PedidoNaCozinha> concluidosDaUnidadeDesde(String unidadeId, java.time.Instant desde) {
            return pedidos.values().stream().filter(p -> p.unidadeId().equals(unidadeId))
                    .filter(p -> p.concluidoEm().filter(em -> !em.isBefore(desde)).isPresent()).toList();
        }

        public List<PedidoNaCozinha> todos() {
            return List.copyOf(pedidos.values());
        }
    }

    public static class Alertas implements AlertaRepositorio {

        private final List<AlertaDeAtraso> alertas = new ArrayList<>();

        @Override
        public void salvar(AlertaDeAtraso alerta) {
            if (existeParaPedido(alerta.pedidoId())) {
                throw new IllegalStateException("o pedido já tem alerta");
            }
            alertas.add(alerta);
        }

        @Override
        public boolean existeParaPedido(String pedidoId) {
            return alertas.stream().anyMatch(alerta -> alerta.pedidoId().equals(pedidoId));
        }

        @Override
        public List<AlertaDeAtraso> daUnidade(String unidadeId) {
            return alertas.stream().filter(alerta -> alerta.unidadeId().equals(unidadeId)).toList();
        }
    }
}
