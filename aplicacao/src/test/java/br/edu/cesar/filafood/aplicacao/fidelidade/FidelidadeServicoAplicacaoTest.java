package br.edu.cesar.filafood.aplicacao.fidelidade;

import static org.junit.jupiter.api.Assertions.*;
import br.edu.cesar.filafood.dominio.fidelidade.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class FidelidadeServicoAplicacaoTest {
    final Memoria repo = new Memoria();
    FidelidadeServicoAplicacao servico() {
        return new FidelidadeServicoAplicacao(repo, Clock.fixed(Instant.parse("2026-11-29T18:00:00Z"), ZoneOffset.UTC));
    }
    String oferta() { return servico().cadastrarRecompensa("Lanche", "p1", 1, 40, true); }
    void creditar() { servico().confirmarEntrega("c1", "p0", new BigDecimal("100"), null); }
    @Test void consultaContaInexistenteNaoGrava() {
        assertEquals(0, servico().consultarConta("c1").saldo()); assertTrue(repo.contas.isEmpty());
    }
    @Test void replaySobreviveAExclusaoDaOferta() {
        creditar(); var id = oferta(); var r = servico().resgatar("c1", "r1", id);
        servico().alterarEstadoDaRecompensa(id, FidelidadeServicoAplicacao.AcaoDoCatalogo.EXCLUIR);
        assertEquals(r, servico().resgatar("c1", "r1", id));
        assertEquals(60, servico().consultarConta("c1").saldo()); assertTrue(servico().catalogo().isEmpty());
    }
    @Test void saldoDeUmClienteNaoPodeSerUsadoPorOutro() {
        creditar(); var id = oferta();
        assertThrows(RegraDeNegocioException.class, () -> servico().resgatar("c2", "r1", id));
        assertEquals(100, servico().consultarConta("c1").saldo());
        assertEquals(0, servico().consultarConta("c2").saldo());
    }
    @Test void entregaComResgateInvalidoNaoSalvaCreditoParcial() {
        creditar(); int antes = repo.gravacoes;
        assertThrows(RegraDeNegocioException.class, () -> servico().confirmarEntrega("c1", "p2", BigDecimal.TEN, "inexistente"));
        assertEquals(antes, repo.gravacoes); assertEquals(100, servico().consultarConta("c1").saldo());
    }
    @Test void entregaComRecompensaConcluiECreditaUmaVez() {
        creditar(); var id = oferta(); servico().resgatar("c1", "r1", id);
        servico().vincularResgate("c1", "r1", "p2", "c1", true, true);
        servico().confirmarEntrega("c1", "p2", new BigDecimal("19.90"), "r1");
        servico().confirmarEntrega("c1", "p2", new BigDecimal("19.9"), "r1");
        var s = servico().consultarConta("c1");
        assertEquals(79, s.saldo()); assertEquals(3, s.extrato().size());
        assertEquals(Resgate.Estado.ENTREGUE, s.resgates().get("r1").estado());
    }
    @Test void clienteVazioEIdReutilizadoParaOutraOfertaSaoRecusados() {
        assertThrows(RegraDeNegocioException.class, () -> servico().consultarConta(" "));
        creditar(); var id = oferta(); servico().resgatar("c1", "r1", id);
        assertThrows(RegraDeNegocioException.class, () -> servico().resgatar("c1", "r1", oferta()));
        assertEquals(60, servico().consultarConta("c1").saldo());
    }
    /** Dublê de armazenamento por fotografia, sem pretensão de simular transação ou lock real. */
    @Test void catalogoAdministrativoPermiteEncontrarEReativarOfertaInativa() {
        var id = oferta();
        servico().alterarEstadoDaRecompensa(id, FidelidadeServicoAplicacao.AcaoDoCatalogo.DESATIVAR);
        assertTrue(servico().catalogo().isEmpty());
        assertEquals(Recompensa.Estado.INATIVA, servico().catalogoAdministrativo().getFirst().estado());
        servico().alterarEstadoDaRecompensa(id, FidelidadeServicoAplicacao.AcaoDoCatalogo.REATIVAR);
        assertEquals(1, servico().catalogo().size());
        servico().alterarEstadoDaRecompensa(id, FidelidadeServicoAplicacao.AcaoDoCatalogo.EXCLUIR);
        assertTrue(servico().catalogoAdministrativo().isEmpty());
    }
    static class Memoria implements FidelidadeRepositorioAplicacao {
        final Map<String, EstadoPersistidoDaConta> contas = new HashMap<>();
        final Map<String, EstadoPersistidoDaRecompensa> ofertas = new HashMap<>();
        int gravacoes;
        public Optional<ContaDeFidelidade> consultarConta(String id) { return Optional.ofNullable(contas.get(id)).map(ContaDeFidelidade::reconstituir); }
        public ContaDeFidelidade bloquearOuCriarConta(String id) { return consultarConta(id).orElseGet(() -> new ContaDeFidelidade(id)); }
        public void atualizarConta(ContaDeFidelidade c) { contas.put(c.clienteId(), c.estadoPersistido()); gravacoes++; }
        public void inserirRecompensa(Recompensa r) { ofertas.put(r.oferta().recompensaId(), r.estadoPersistido()); }
        public Optional<Recompensa> bloquearRecompensa(String id) { return Optional.ofNullable(ofertas.get(id)).map(Recompensa::reconstituir); }
        public void atualizarRecompensa(Recompensa r) { inserirRecompensa(r); }
        public List<Recompensa> listarRecompensasNaoExcluidas() {
            return ofertas.values().stream().filter(s -> s.estado() != Recompensa.Estado.EXCLUIDA).map(Recompensa::reconstituir).toList();
        }
        public List<Recompensa> listarRecompensasAtivas() {
            return ofertas.values().stream().filter(s -> s.estado() == Recompensa.Estado.ATIVA).map(Recompensa::reconstituir).toList();
        }
    }
}
