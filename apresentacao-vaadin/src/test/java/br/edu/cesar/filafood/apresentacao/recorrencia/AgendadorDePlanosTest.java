package br.edu.cesar.filafood.apresentacao.recorrencia;
import br.edu.cesar.filafood.aplicacao.recorrencia.*;
import br.edu.cesar.filafood.dominio.recorrencia.Ocorrencia;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AgendadorDePlanosTest {
    static class ServicoDeTeste extends PedidosRecorrentesServicoAplicacao {
        final List<String> processados = new ArrayList<>();
        final List<String> cursores = new ArrayList<>();
        final boolean bancoIndisponivel;
        boolean falhaRegistrada;
        ServicoDeTeste(boolean bancoIndisponivel) { super(null,null,null,null,null); this.bancoIndisponivel=bancoIndisponivel; }
        @Override public List<AgendamentoDePlanos.Referencia> candidatos(String cursor) {
            cursores.add(cursor);
            return cursor.isEmpty() ? List.of(new AgendamentoDePlanos.Referencia("a","c1"), new AgendamentoDePlanos.Referencia("b","c2")) : List.of();
        }
        @Override public Optional<Ocorrencia> processar(String cliente, String id) {
            processados.add(id);
            if (id.equals("a")) throw new IllegalStateException("falha de teste");
            return Optional.empty();
        }
        @Override public void registrarFalha(String id, String mensagem) {
            if (bancoIndisponivel) throw new IllegalStateException("banco indisponível");
            falhaRegistrada = true;
        }
    }
    @Test void umaFalhaNaoImpedeOutroPlanoEAvancaCursor() {
        var servico = new ServicoDeTeste(false); new AgendadorDePlanos(servico).executar();
        assertTrue(servico.falhaRegistrada);
        assertEquals(List.of("a","b"),servico.processados);
        assertEquals(List.of("","b"),servico.cursores);
    }
    @Test void bancoForaDoArAoRegistrarFalhaNaoInterrompeDemaisPlanos() {
        var servico = new ServicoDeTeste(true); new AgendadorDePlanos(servico).executar();
        assertEquals(List.of("a","b"),servico.processados);
    }
}
