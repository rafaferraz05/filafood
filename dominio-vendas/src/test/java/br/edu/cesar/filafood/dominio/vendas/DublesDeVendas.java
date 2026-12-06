package br.edu.cesar.filafood.dominio.vendas;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Dublês em memória das portas do domínio de vendas, só para os cenários BDD. */
final class DublesDeVendas {

    private DublesDeVendas() {
    }

    static final class Pedidos implements PedidosContados {
        final Map<String, List<PedidoContado>> porUnidade = new HashMap<>();

        void adicionar(String unidade, PedidoContado pedido) {
            porUnidade.computeIfAbsent(unidade, u -> new ArrayList<>()).add(pedido);
        }

        int total(String unidade) {
            return porUnidade.getOrDefault(unidade, List.of()).size();
        }

        @Override
        public List<PedidoContado> concluidosDaUnidade(String unidadeId, LocalDate inicio, LocalDate fim,
                Modalidade modalidade) {
            return porUnidade.getOrDefault(unidadeId, List.of()).stream()
                    .filter(p -> !p.conclusao().isBefore(inicio) && !p.conclusao().isAfter(fim))
                    .filter(p -> modalidade.aceita(p.modalidade()))
                    .toList();
        }
    }

    static final class Funcionarios implements FuncionariosDaUnidade {
        final Map<String, FuncionarioDaUnidade> todos = new HashMap<>();

        @Override
        public Optional<FuncionarioDaUnidade> porId(String funcionarioId) {
            return Optional.ofNullable(todos.get(funcionarioId));
        }
    }

    static final class Configuracoes implements ConfiguracaoDoRelatorioRepositorio {
        final Map<String, ConfiguracaoDoRelatorio> porUnidade = new HashMap<>();

        @Override
        public Optional<ConfiguracaoDoRelatorio> daUnidade(String unidadeId) {
            return Optional.ofNullable(porUnidade.get(unidadeId));
        }

        @Override
        public void salvar(ConfiguracaoDoRelatorio configuracao) {
            porUnidade.put(configuracao.unidadeId(), configuracao);
        }
    }

    static final class Relatorios implements RelatorioRepositorio {
        final List<RelatorioDeVendas> guardados = new ArrayList<>();

        @Override
        public Optional<RelatorioDeVendas> porId(RelatorioId id) {
            return guardados.stream().filter(r -> r.getId().equals(id)).findFirst();
        }

        @Override
        public List<RelatorioDeVendas> daUnidade(String unidadeId) {
            return guardados.stream().filter(r -> r.getUnidadeId().equals(unidadeId))
                    .sorted(Comparator.comparing(RelatorioDeVendas::getSalvoEm).reversed()).toList();
        }

        @Override
        public boolean existeComNome(String unidadeId, String nome) {
            return guardados.stream()
                    .anyMatch(r -> r.getUnidadeId().equals(unidadeId) && r.getNome().equalsIgnoreCase(nome));
        }

        @Override
        public void salvar(RelatorioDeVendas relatorio) {
            guardados.add(relatorio);
        }

        @Override
        public void excluir(RelatorioId id) {
            guardados.removeIf(r -> r.getId().equals(id));
        }
    }

    /** Relógio que os cenários avançam à mão. */
    static final class RelogioAjustavel extends Clock {
        private Instant agora;

        RelogioAjustavel(Instant inicial) {
            this.agora = inicial;
        }

        void avancarMinutos(long minutos) {
            agora = agora.plusSeconds(minutos * 60);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return agora;
        }
    }
}
