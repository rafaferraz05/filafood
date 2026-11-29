package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.fidelidade;

import static org.junit.jupiter.api.Assertions.*;
import br.edu.cesar.filafood.dominio.fidelidade.*;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class FidelidadeMapperTest {
    static final Instant AGORA = Instant.parse("2026-11-29T18:00:00Z");
    static ContaDeFidelidade conta() {
        var c = new ContaDeFidelidade("c1"); c.creditarEntrega("p0", new BigDecimal("100.90"), AGORA); return c;
    }
    static Recompensa recompensa() { return new Recompensa("o1", "Lanche", "produto", 1, 40, true); }
    static ContaDeFidelidade restaurar(ContaDeFidelidade c) { return FidelidadeMapper.paraDominio(FidelidadeMapper.paraJpa(c)); }
    @Test void recuperaCreditoSemRepetirPontos() {
        var c = conta(); var r = restaurar(c);
        assertEquals(c.estadoPersistido(), r.estadoPersistido());
        assertFalse(r.creditarEntrega("p0", new BigDecimal("100.900"), AGORA));
        assertEquals(100, r.saldo());
    }
    @Test void cancelamentoContinuaIdempotenteDepoisDeRecuperar() {
        var c = conta(); c.resgatar("r1", recompensa(), AGORA); c.cancelarResgate("r1", AGORA);
        var r = restaurar(c); assertFalse(r.cancelarResgate("r1", AGORA));
        assertEquals(100, r.saldo()); assertEquals(3, r.extrato().size());
    }
    @Test void recuperaHistoricoParaIgnorarEventoDePedidoAntigo() {
        var c = conta(); c.resgatar("r1", recompensa(), AGORA);
        c.vincularResgate("r1", "p1", "c1", true, true);
        c.liberarResgate("r1", "p1", ContaDeFidelidade.MotivoDaLiberacao.PEDIDO_CANCELADO);
        c.vincularResgate("r1", "p2", "c1", true, true);
        var r = restaurar(c); assertFalse(r.concluirResgate("r1", "p1"));
        assertFalse(r.liberarResgate("r1", "p1", ContaDeFidelidade.MotivoDaLiberacao.FALHA_DEFINITIVA));
        assertEquals("p2", r.resgate("r1").orElseThrow().pedidoId());
        assertEquals(2, r.estadoPersistido().historicoDeVinculos().size());
    }
    @Test void ofertaExcluidaEHistoricoSaoRecuperadosSemReativar() {
        var c = conta(); var oferta = recompensa(); c.resgatar("r1", oferta, AGORA);
        oferta.editar("Novo", "outro", 2, 80, true); oferta.excluir();
        var r = FidelidadeMapper.paraDominio(FidelidadeMapper.paraJpa(oferta));
        assertEquals(Recompensa.Estado.EXCLUIDA, r.estado());
        assertEquals("Lanche", restaurar(c).resgate("r1").orElseThrow().oferta().nome());
    }
    @Test void rejeitaSaldoPersistidoDivergenteDoExtrato() {
        var j = FidelidadeMapper.paraJpa(conta()); j.saldo = 200;
        assertThrows(RegraDeNegocioException.class, () -> FidelidadeMapper.paraDominio(j));
    }
    @Test void acrescentaMovimentoSemSubstituirHistoricoExistente() {
        var c = conta(); var j = FidelidadeMapper.paraJpa(c); var primeiro = j.extrato.get(0);
        c.resgatar("r1", recompensa(), AGORA); FidelidadeMapper.atualizar(j, c);
        assertSame(primeiro, j.extrato.get(0)); assertEquals(2, j.extrato.size());
        assertEquals(c.estadoPersistido(), FidelidadeMapper.paraDominio(j).estadoPersistido());
    }
}
