package br.edu.cesar.filafood.aplicacao.entrega;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.edu.cesar.filafood.aplicacao.entrega.despacho.DespachoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.entrega.entrega.EntregaResumo;
import br.edu.cesar.filafood.aplicacao.entrega.entrega.EntregaServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.entrega.entrega.ResultadoDaFalha;
import br.edu.cesar.filafood.aplicacao.entrega.evento.BarramentoDeEventosSimples;
import br.edu.cesar.filafood.aplicacao.entrega.evento.PedidoDaEntregaListener;
import br.edu.cesar.filafood.aplicacao.entrega.evento.PublicadorDeEventos;
import br.edu.cesar.filafood.aplicacao.entrega.pedido.PedidoDaEntrega;
import br.edu.cesar.filafood.aplicacao.entrega.pedido.PedidoDaEntregaRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.entrega.Coordenada;
import br.edu.cesar.filafood.dominio.entrega.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.entrega.despacho.Despacho;
import br.edu.cesar.filafood.dominio.entrega.despacho.MenorCargaMaisAntiga;
import br.edu.cesar.filafood.dominio.entrega.entrega.DesfechoDaFalha;
import br.edu.cesar.filafood.dominio.entrega.entrega.Entrega;
import br.edu.cesar.filafood.dominio.entrega.entrega.EntregaId;
import br.edu.cesar.filafood.dominio.entrega.entrega.EntregaRepositorio;
import br.edu.cesar.filafood.dominio.entrega.entrega.EstadoDaEntrega;
import br.edu.cesar.filafood.dominio.entrega.entrega.MotivoDaFalha;
import br.edu.cesar.filafood.dominio.entrega.entrega.evento.EventoDeEntrega;
import br.edu.cesar.filafood.dominio.entrega.entregador.Entregador;
import br.edu.cesar.filafood.dominio.entrega.entregador.EntregadorId;
import br.edu.cesar.filafood.dominio.entrega.entregador.EntregadorRepositorio;
import br.edu.cesar.filafood.dominio.entrega.zona.EscolhaDaZona;
import br.edu.cesar.filafood.dominio.entrega.zona.PoliticaDeTaxaPorZona;
import br.edu.cesar.filafood.dominio.entrega.zona.ZonaDeEntrega;
import br.edu.cesar.filafood.dominio.entrega.zona.ZonaDeEntregaRepositorio;
import br.edu.cesar.filafood.dominio.entrega.zona.ZonaId;

/** Fluxo de aplicação da F2: despacho automático, retirada, entrega, falha e cancelamento. */
class FluxoDeEntregaAplicacaoTest {

    private static final String UNIDADE = "unidade-1";
    private static final String PEDIDO = "pedido-1";

    private EntregadorRepositorio entregadores;
    private ZonaDeEntregaRepositorio zonas;
    private EntregaRepositorio entregas;
    private PedidosFake pedidos;
    private List<EventoDeEntrega> eventos;
    private DespachoServicoAplicacao despacho;
    private EntregaServicoAplicacao servico;

    @BeforeEach
    void montar() {
        entregadores = new EntregadoresFake();
        zonas = new ZonasFake();
        entregas = new EntregasFake();
        pedidos = new PedidosFake();
        eventos = new ArrayList<>();

        ZonaDeEntrega zona = new ZonaDeEntrega(ZonaId.novo(), UNIDADE, "Centro", new Coordenada(0, 0), 5,
                new BigDecimal("5.00"), 2, new BigDecimal("1.50"), new BigDecimal("10.00"),
                new BigDecimal("30.00"));
        zonas.salvar(zona);

        Entregador ana = new Entregador(EntregadorId.novo(), UNIDADE, "Ana", Set.of("Centro"), 2);
        Entregador bruno = new Entregador(EntregadorId.novo(), UNIDADE, "Bruno", Set.of("Centro"), 2);
        entregadores.salvar(ana);
        entregadores.salvar(bruno);

        pedidos.pedidos.put(PEDIDO, new PedidoDaEntrega(PEDIDO, UNIDADE, EstadoDoPedido.CONCLUIDO,
                new BigDecimal("25.00"), new Coordenada(0, 0), "Rua do Cliente, 10"));

        PublicadorDeEventos publicador = new BarramentoDeEventosSimples(
                List.of(new PedidoDaEntregaListener(pedidos)));
        despacho = new DespachoServicoAplicacao(entregas, entregadores, zonas, pedidos,
                new Despacho(new MenorCargaMaisAntiga(), new PoliticaDeTaxaPorZona()), new EscolhaDaZona(),
                evento -> {
                    eventos.add(evento);
                    publicador.publicar(evento);
                });
        servico = new EntregaServicoAplicacao(entregas, entregadores, pedidos, evento -> {
            eventos.add(evento);
            publicador.publicar(evento);
        });
    }

    @Test
    void despachaAutomaticamenteERegistraRetiradaEEntrega() {
        String entregaId = despacho.criarEntregaDoPedido(PEDIDO);

        Entrega despachada = entregas.porId(new EntregaId(UUID.fromString(entregaId))).orElseThrow();
        assertEquals(EstadoDaEntrega.DESPACHADA, despachada.estado());
        assertNotNull(despachada.entregador());
        assertEquals(1, despachada.entregador().cargaEmAndamento());

        servico.registrarRetirada(entregaId);
        servico.registrarEntrega(entregaId, "Maria");

        Entrega entregue = entregas.porId(new EntregaId(UUID.fromString(entregaId))).orElseThrow();
        assertEquals(EstadoDaEntrega.ENTREGUE, entregue.estado());
        assertEquals(0, entregue.entregador().cargaEmAndamento());
        assertTrue(eventos.stream().anyMatch(evento -> evento instanceof
                br.edu.cesar.filafood.dominio.entrega.entrega.evento.EntregaConcluida));
    }

    @Test
    void falhaCriaNovaTentativaESegundaFalhaCancelaOPedido() {
        String primeira = despacho.criarEntregaDoPedido(PEDIDO);
        servico.registrarRetirada(primeira);
        ResultadoDaFalha primeiraFalha = servico.registrarFalha(primeira,
                MotivoDaFalha.PROBLEMA_NO_TRANSPORTE, "trânsito");

        assertEquals(DesfechoDaFalha.NOVA_TENTATIVA, primeiraFalha.desfecho());
        assertNotNull(primeiraFalha.novaEntregaId());
        assertEquals(EstadoDoPedido.CONCLUIDO, pedidos.porId(PEDIDO).estado());

        assertTrue(despacho.despacharPendentes(UNIDADE) >= 1);
        servico.registrarRetirada(primeiraFalha.novaEntregaId());
        ResultadoDaFalha segundaFalha = servico.registrarFalha(primeiraFalha.novaEntregaId(),
                MotivoDaFalha.RECUSA_DO_CLIENTE, "cliente recusou");

        assertEquals(DesfechoDaFalha.PEDIDO_CANCELADO, segundaFalha.desfecho());
        assertEquals(EstadoDoPedido.CANCELADO, pedidos.porId(PEDIDO).estado());
    }

    @Test
    void listaEntregasAtivasDoEntregadorComTimeline() {
        String entregaId = despacho.criarEntregaDoPedido(PEDIDO);
        Entrega entrega = entregas.porId(new EntregaId(UUID.fromString(entregaId))).orElseThrow();
        List<EntregaResumo> resumos = servico.listarDoEntregador(entrega.entregador().id().toString());
        assertEquals(1, resumos.size());
        assertEquals(EstadoDaEntrega.DESPACHADA, resumos.get(0).estado());
        assertTrue(resumos.get(0).timeline().size() >= 2);
    }

    private static final class EntregadoresFake implements EntregadorRepositorio {
        private final Map<String, Entregador> porId = new LinkedHashMap<>();

        @Override
        public void salvar(Entregador entregador) {
            porId.put(entregador.id().toString(), entregador);
        }

        @Override
        public Optional<Entregador> porId(EntregadorId id) {
            return Optional.ofNullable(porId.get(id.toString()));
        }

        @Override
        public Optional<Entregador> porNome(String unidadeId, String nome) {
            return porId.values().stream()
                    .filter(entregador -> entregador.unidadeId().equals(unidadeId) && entregador.nome().equals(nome))
                    .findFirst();
        }

        @Override
        public List<Entregador> daUnidade(String unidadeId) {
            return porId.values().stream().filter(entregador -> entregador.unidadeId().equals(unidadeId)).toList();
        }
    }

    private static final class ZonasFake implements ZonaDeEntregaRepositorio {
        private final Map<String, ZonaDeEntrega> porId = new LinkedHashMap<>();

        @Override
        public void salvar(ZonaDeEntrega zona) {
            porId.put(zona.id().toString(), zona);
        }

        @Override
        public Optional<ZonaDeEntrega> porId(ZonaId id) {
            return Optional.ofNullable(porId.get(id.toString()));
        }

        @Override
        public Optional<ZonaDeEntrega> porNome(String unidadeId, String nome) {
            return porId.values().stream()
                    .filter(zona -> zona.unidadeId().equals(unidadeId) && zona.nome().equals(nome))
                    .findFirst();
        }

        @Override
        public List<ZonaDeEntrega> daUnidade(String unidadeId) {
            return porId.values().stream().filter(zona -> zona.unidadeId().equals(unidadeId)).toList();
        }
    }

    private static final class EntregasFake implements EntregaRepositorio {
        private final Map<String, Entrega> porId = new LinkedHashMap<>();

        @Override
        public void salvar(Entrega entrega) {
            porId.put(entrega.id().toString(), entrega);
        }

        @Override
        public void flush() {
        }

        @Override
        public Optional<Entrega> porId(EntregaId id) {
            return Optional.ofNullable(porId.get(id.toString()));
        }

        @Override
        public List<Entrega> aguardando(String unidadeId) {
            return porId.values().stream()
                    .filter(entrega -> entrega.unidadeId().equals(unidadeId))
                    .filter(entrega -> entrega.estado() == EstadoDaEntrega.AGUARDANDO)
                    .toList();
        }

        @Override
        public List<Entrega> ativasDaUnidade(String unidadeId) {
            return porId.values().stream()
                    .filter(entrega -> entrega.unidadeId().equals(unidadeId))
                    .filter(entrega -> entrega.estado() != EstadoDaEntrega.ENTREGUE
                            && entrega.estado() != EstadoDaEntrega.FALHA)
                    .toList();
        }

        @Override
        public Optional<Entrega> doPedido(String pedido) {
            return porId.values().stream()
                    .filter(entrega -> entrega.pedido().equals(pedido))
                    .max(java.util.Comparator.comparingInt(Entrega::tentativa));
        }

        @Override
        public List<Entrega> ativasDoEntregador(String entregadorId) {
            return porId.values().stream()
                    .filter(entrega -> entrega.entregador() != null
                            && entrega.entregador().id().toString().equals(entregadorId))
                    .filter(entrega -> entrega.estado() != EstadoDaEntrega.ENTREGUE
                            && entrega.estado() != EstadoDaEntrega.FALHA)
                    .toList();
        }
    }

    private static final class PedidosFake implements PedidoDaEntregaRepositorioAplicacao {
        private final Map<String, PedidoDaEntrega> pedidos = new LinkedHashMap<>();

        @Override
        public PedidoDaEntrega porId(String pedidoId) {
            PedidoDaEntrega pedido = pedidos.get(pedidoId);
            if (pedido == null) {
                throw new br.edu.cesar.filafood.dominio.entrega.RegraDeNegocioException("pedido não encontrado");
            }
            return pedido;
        }

        @Override
        public void marcarCancelado(String pedidoId) {
            PedidoDaEntrega atual = porId(pedidoId);
            pedidos.put(pedidoId, new PedidoDaEntrega(atual.id(), atual.unidadeId(),
                    EstadoDoPedido.CANCELADO, atual.valor(), atual.endereco(), atual.enderecoTexto()));
        }
    }
}
