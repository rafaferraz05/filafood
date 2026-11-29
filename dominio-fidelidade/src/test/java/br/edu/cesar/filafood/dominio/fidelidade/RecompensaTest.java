package br.edu.cesar.filafood.dominio.fidelidade;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RecompensaTest {
    private Recompensa recompensa() { return new Recompensa("r1", "Clássico", "p1", 1, 80, true); }

    @Test void nasceAtivaEEdicaoValidaMantemIdentidadeEEstado() {
        var r = recompensa();
        assertEquals(Recompensa.Estado.ATIVA, r.estado());
        r.desativar();
        r.editar("Especial", "p2", 2, 90, true);
        assertEquals("r1", r.oferta().recompensaId());
        assertEquals("Especial", r.oferta().nome());
        assertEquals(Recompensa.Estado.INATIVA, r.estado());
    }
    @Test void edicaoInvalidaPreservaTodosOsCampos() {
        var r = recompensa();
        var anterior = r.oferta();
        assertThrows(RegraDeNegocioException.class, () -> r.editar("Novo", "p2", 2, 0, true));
        assertEquals(anterior, r.oferta());
    }
    @Test void exigeNomeQuantidadeCustoEProdutoAtivo() {
        assertThrows(RegraDeNegocioException.class, () -> new Recompensa("r", " ", "p", 1, 80, true));
        assertThrows(RegraDeNegocioException.class, () -> new Recompensa("r", "Nome", "p", 0, 80, true));
        assertThrows(RegraDeNegocioException.class, () -> new Recompensa("r", "Nome", "p", 1, -1, true));
        assertThrows(RegraDeNegocioException.class, () -> new Recompensa("r", "Nome", "p", 1, 80, false));
    }
    @Test void ofertaInativaNaoAceitaResgateAteReativar() {
        var r = recompensa();
        r.desativar();
        assertThrows(RegraDeNegocioException.class, r::paraNovoResgate);
        r.reativar();
        assertEquals(80, r.paraNovoResgate().custoEmPontos());
    }
    @Test void exclusaoRetiraDoCatalogoEPreservaRegistro() {
        var r = recompensa();
        var anterior = r.oferta();
        r.excluir();
        r.excluir();
        assertFalse(r.apareceNoCatalogo());
        assertEquals(anterior, r.oferta());
        assertThrows(RegraDeNegocioException.class, r::reativar);
        assertThrows(RegraDeNegocioException.class, () -> r.editar("Outro", "p", 1, 20, true));
    }
}
