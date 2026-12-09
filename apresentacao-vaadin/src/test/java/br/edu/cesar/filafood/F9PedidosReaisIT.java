package br.edu.cesar.filafood;

import java.math.BigDecimal;
import java.sql.DriverManager;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoClienteServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.recorrencia.*;
import br.edu.cesar.filafood.dominio.recorrencia.*;
import static org.junit.jupiter.api.Assertions.*;

/** Contexto real, serviços F4/F10/F11 e schema PostgreSQL exclusivo por execução. */
@EnabledIfEnvironmentVariable(named = "F9_TEST_JDBC_URL", matches = ".+")
class F9PedidosReaisIT {
    static final String SCHEMA = "f9_real_" + UUID.randomUUID().toString().replace("-", "");
    static final String UNIDADE = "00000000-0000-0000-0000-000000000001";
    static final String PRODUTO = "00000000-0000-0000-0000-000000000301";
    static final String PAO = "00000000-0000-0000-0000-000000000101";
    static String url, user, password;

    static ConfigurableApplicationContext contexto;

    @BeforeAll static void banco() throws Exception {
        url = System.getenv("F9_TEST_JDBC_URL");
        user = System.getenv().getOrDefault("F9_TEST_DB_USER", "postgres");
        password = System.getenv().getOrDefault("F9_TEST_DB_PASSWORD", "");
        try (var c = DriverManager.getConnection(url, user, password); var s = c.createStatement()) {
            s.execute("create schema " + SCHEMA);
        }
        var propriedades = new java.util.HashMap<String, Object>();
        propriedades.put("spring.autoconfigure.exclude", "com.vaadin.flow.spring.SpringBootAutoConfiguration");
        propriedades.put("spring.datasource.url", url + (url.contains("?") ? "&" : "?") + "currentSchema=" + SCHEMA);
        propriedades.put("spring.datasource.username", user);
        propriedades.put("spring.datasource.password", password);
        propriedades.put("spring.jpa.hibernate.ddl-auto", "validate");
        propriedades.put("spring.jpa.properties.hibernate.default_schema", SCHEMA);
        propriedades.put("spring.flyway.schemas", SCHEMA);
        propriedades.put("spring.flyway.locations", "classpath:db/migration,classpath:db/seed");
        propriedades.put("filafood.recorrencia.ativa", "false");
        contexto = new SpringApplicationBuilder(VaadinAplicacao.class).web(WebApplicationType.NONE)
                .profiles("f9-it").properties(propriedades).run();
    }

    @AfterAll static void limpar() throws Exception {
        if (contexto != null) contexto.close();
        if (url != null) try (var c = DriverManager.getConnection(url, user, password); var s = c.createStatement()) {
            s.execute("drop schema " + SCHEMA + " cascade");
        }
    }


    static final ZoneId FUSO = ZoneId.of("America/Recife");
    static final LocalDate DATA = LocalDate.now(FUSO);
    static final Instant AGORA = DATA.atTime(10, 1).atZone(FUSO).toInstant();
    PlanosRecorrentesRepositorioAplicacao planos;
    AgendamentoDePlanos agendamento;
    RecorrenciaServicoAplicacao controles;
    PedidoClienteServicoAplicacao pedidos;
    PedidosRecorrentesServicoAplicacao real;
    JdbcTemplate sql;
    UUID cliente;
    @BeforeEach void preparar() {
        planos = contexto.getBean(PlanosRecorrentesRepositorioAplicacao.class);
        agendamento = contexto.getBean(AgendamentoDePlanos.class);
        controles = contexto.getBean(RecorrenciaServicoAplicacao.class);
        pedidos = contexto.getBean(PedidoClienteServicoAplicacao.class);
        real = contexto.getBean(PedidosRecorrentesServicoAplicacao.class);
        sql = new JdbcTemplate(contexto.getBean(DataSource.class)); cliente = UUID.randomUUID();
    }
    <T> T tx(Supplier<T> acao) {
        return new TransactionTemplate(contexto.getBean(PlatformTransactionManager.class)).execute(s -> acao.get());
    }
    AgendaSemanal agenda(LocalDate data) {
        return new AgendaSemanal(Set.of(data.getDayOfWeek()), data, LocalTime.of(10, 0), LocalTime.NOON, LocalTime.of(13, 0), FUSO);
    }
    String plano(String limite) { return plano(limite, DATA); }
    String plano(String limite, LocalDate data) {
        String id = UUID.randomUUID().toString();
        tx(() -> {
            var p = new PlanoRecorrente(id, cliente.toString(), "Plano teste", "endereco", List.of(new ItemDoPlano(PRODUTO, 1)),
                    agenda(data), new BigDecimal(limite), data.atTime(9, 0).atZone(FUSO).toInstant());
            planos.inserir(p); agendamento.configurar(id, new EntregaDoPlano("Cliente F9", "Rua teste, 100", "Boa Viagem")); return null;
        }); return id;
    }
    PedidosRecorrentesServicoAplicacao executor(Instant quando, PlanosRecorrentesRepositorioAplicacao repo) {
        return new PedidosRecorrentesServicoAplicacao(controles, repo, agendamento, pedidos, contexto.getBean(br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao.class), Clock.fixed(quando, FUSO));
    }
    Optional<Ocorrencia> processar(String id) { return tx(() -> executor(AGORA, planos).processar(cliente.toString(), id)); }
    int numeroPedidos() { return sql.queryForObject("select count(*) from pedido where cliente_id=?", Integer.class, cliente); }
    @Test void criaPedidoRealComItensCozinhaEReplaySemDuplicar() {
        String id = plano("50.00"); var o = processar(id).orElseThrow();
        assertEquals(Ocorrencia.Estado.PEDIDO_REGISTRADO, o.estado());
        assertEquals(new BigDecimal("27.90"), o.totalProdutos());
        assertEquals("ENVIADO", pedidos.obter(cliente, UUID.fromString(o.pedidoId())).estado().name());
        assertEquals(1, sql.queryForObject("select count(*) from item_pedido where pedido_id=?::uuid", Integer.class, o.pedidoId()));
        assertEquals(1, sql.queryForObject("select count(*) from item_preparo where pedido_id=?::uuid", Integer.class, o.pedidoId()));
        assertEquals(o.pedidoId(), processar(id).orElseThrow().pedidoId());
        assertEquals(1, numeroPedidos());
        assertEquals(1, controles.consultar(cliente.toString(), id).ocorrencias().size());
    }
    @Test void limiteExcedidoCongelaNaoGeradaSemCriarPedido() {
        String id = plano("1.00"); var o = processar(id).orElseThrow();
        assertEquals(Ocorrencia.Estado.NAO_GERADA, o.estado()); assertEquals(0, numeroPedidos());
        assertEquals(o, processar(id).orElseThrow());
        assertTrue(o.motivo().contains("limite"));
    }
    @Test void duasExecucoesConcorrentesGeramUmPedido() throws Exception {
        String id = plano("50.00"); var iniciar = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Callable<Ocorrencia> tarefa = () -> { iniciar.await(); return processar(id).orElseThrow(); };
            var a = pool.submit(tarefa); var b = pool.submit(tarefa); iniciar.countDown();
            assertEquals(a.get(20, TimeUnit.SECONDS).pedidoId(), b.get(20, TimeUnit.SECONDS).pedidoId());
        }
        assertEquals(1, numeroPedidos());
    }
    @Test void falhaDepoisDoEnvioDesfazPedidoECozinhaEPermiteRetentar() {
        String id = plano("50.00");
        var quebrado = new PlanosRecorrentesRepositorioAplicacao() {
            public void inserir(PlanoRecorrente p) { planos.inserir(p); }
            public Optional<PlanoRecorrente> buscarDoCliente(String i, String c) { return planos.buscarDoCliente(i,c); }
            public Optional<PlanoRecorrente> bloquearDoCliente(String i, String c) { return planos.bloquearDoCliente(i,c); }
            public List<PlanoRecorrente> listarDoCliente(String c) { return planos.listarDoCliente(c); }
            public void atualizar(PlanoRecorrente p) { throw new IllegalStateException("falha simulada após envio"); }
        };
        assertThrows(IllegalStateException.class, () -> tx(() -> executor(AGORA, quebrado).processar(cliente.toString(), id)));
        assertEquals(0, numeroPedidos());
        assertTrue(controles.consultar(cliente.toString(), id).ocorrencias().isEmpty());
        assertEquals(Ocorrencia.Estado.PEDIDO_REGISTRADO, processar(id).orElseThrow().estado());
        assertEquals(1, numeroPedidos());
    }
    @Test void pausaERetomadaNaoRecuperamHorarioPerdido() {
        String id = plano("50.00");
        tx(() -> { new RecorrenciaServicoAplicacao(planos, Clock.fixed(AGORA.minusSeconds(120),FUSO)).pausar(cliente.toString(),id); return null; });
        assertTrue(processar(id).isEmpty());
        tx(() -> { new RecorrenciaServicoAplicacao(planos, Clock.fixed(AGORA,FUSO)).retomar(cliente.toString(),id); return null; });
        assertTrue(processar(id).isEmpty()); assertEquals(0, numeroPedidos());
    }
    @Test void puloImpedeGeracao() {
        String id = plano("50.00");
        tx(() -> { new RecorrenciaServicoAplicacao(planos, Clock.fixed(AGORA.minusSeconds(120),FUSO)).pular(cliente.toString(),id,DATA); return null; });
        assertEquals(Ocorrencia.Estado.PULADA, processar(id).orElseThrow().estado()); assertEquals(0, numeroPedidos());
    }
    @Test void cancelamentoDoPlanoPreservaPedidoJaGerado() {
        String id = plano("50.00"); var o = processar(id).orElseThrow();
        tx(() -> { new RecorrenciaServicoAplicacao(planos, Clock.fixed(AGORA.plusSeconds(1),FUSO)).cancelar(cliente.toString(),id); return null; });
        assertTrue(processar(id).isEmpty()); assertEquals(1, numeroPedidos());
        assertEquals("ENVIADO", pedidos.obter(cliente, UUID.fromString(o.pedidoId())).estado().name());
    }
    @Test void naoGeraAntesDaHoraNemRecuperaDiaPassado() {
        String futuro = plano("50.00", DATA.plusDays(1));
        String passado = plano("50.00", DATA.minusDays(1));
        String hoje = plano("50.00");
        assertTrue(processar(futuro).isEmpty()); assertTrue(processar(passado).isEmpty());
        assertTrue(tx(() -> executor(AGORA.minusSeconds(120),planos).processar(cliente.toString(),hoje)).isEmpty());
        assertEquals(0, numeroPedidos());
    }
    @Test void cadastroRealUsaClienteEEnderecoERecusaConsultaDeOutroCliente() {
        var a = agenda(DATA.plusDays(1));
        String id = real.cadastrar(cliente, new RecorrenciaServicoAplicacao.NovoPlano("Almoço", "ignorado", List.of(new ItemDoPlano(PRODUTO,1)),a,new BigDecimal("50.00")), new EntregaDoPlano("Ana", "Rua A, 123", "Boa Viagem"));
        assertEquals("Rua A, 123", real.situacao(cliente,id).orElseThrow().entrega().endereco());
        assertThrows(RegraDeRecorrenciaException.class, () -> real.situacao(UUID.randomUUID(),id));
        assertThrows(RegraDeRecorrenciaException.class, () -> controles.pausar(UUID.randomUUID().toString(),id));
    }
    @Test void falhaDePreparoNaoDeixaOcorrenciaAutorizadaOrfa() {
        String id = plano("50.00");
        sql.update("update recorrencia_item set produto_id='00000000-0000-0000-0000-000000000303' where plano_id=?", id);
        assertThrows(RuntimeException.class, () -> processar(id));
        assertEquals(0, numeroPedidos()); assertTrue(controles.consultar(cliente.toString(),id).ocorrencias().isEmpty());
        real.registrarFalha(id, "produto sem configuração de preparo");
        assertNotNull(real.situacao(cliente,id).orElseThrow().ultimoErro());
        sql.update("update recorrencia_item set produto_id=? where plano_id=?", PRODUTO,id);
        assertEquals(Ocorrencia.Estado.PEDIDO_REGISTRADO,processar(id).orElseThrow().estado());
        assertNull(real.situacao(cliente,id).orElseThrow().ultimoErro());
    }

    @Test void cancelamentoDoPedidoNaoCancelaPlanoNemGeraSubstituto() {
        String id = plano("50.00"); var o = processar(id).orElseThrow();
        pedidos.cancelar(cliente, UUID.fromString(o.pedidoId()));
        assertEquals(PlanoRecorrente.Estado.ATIVO, controles.consultar(cliente.toString(),id).estado());
        assertEquals(o.pedidoId(),processar(id).orElseThrow().pedidoId()); assertEquals(1,numeroPedidos());
    }
    @Test void semUnidadeRegistraPedidoRecusadoSemCancelarPlano() {
        String id = plano("50.00");
        tx(() -> { sql.update("update recorrencia_entrega set regiao='regiao sem cobertura' where plano_id=?",id); return null; });
        var o = processar(id).orElseThrow();
        assertEquals("RECUSADO",pedidos.obter(cliente, UUID.fromString(o.pedidoId())).estado().name());
        assertEquals(PlanoRecorrente.Estado.ATIVO,controles.consultar(cliente.toString(),id).estado());
        assertEquals(1,numeroPedidos());
    }
    @Test void recompensaEscolhidaVinculaUmaVezSemAumentarLimiteNemTaxa() {
        var fidelidade = contexto.getBean(br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao.class);
        // Crédito de fixture: as 12 provas F8 cobrem a origem real por entrega/retirada.
        fidelidade.confirmarEntrega(cliente.toString(), UUID.randomUUID().toString(), new BigDecimal("40.00"), null);
        String recompensa = fidelidade.cadastrarRecompensa("Clássico F9",PRODUTO,1,20,true);
        String resgate = UUID.randomUUID().toString(); fidelidade.resgatar(cliente.toString(),resgate,recompensa);
        String id = plano("27.90"); real.escolherResgate(cliente,id,resgate);
        var o = processar(id).orElseThrow();
        assertEquals(new BigDecimal("27.90"),o.totalProdutos());
        assertEquals("VINCULADO",fidelidade.consultarConta(cliente.toString()).resgates().get(resgate).estado().name());
        assertEquals(1,sql.queryForObject("select count(*) from item_pedido where pedido_id=?::uuid and preco_unitario=0",Integer.class,o.pedidoId()));
        assertEquals(2,sql.queryForObject("select sum(quantidade) from item_preparo where pedido_id=?::uuid",Integer.class,o.pedidoId()));
        assertNull(real.situacao(cliente,id).orElseThrow().resgateId());
        assertEquals(o.pedidoId(),processar(id).orElseThrow().pedidoId());
        String semRecompensa = plano("27.90"); var outro = processar(semRecompensa).orElseThrow();
        assertEquals(sql.queryForObject("select taxa_estimada from pedido where id=?::uuid",BigDecimal.class,outro.pedidoId()),
                sql.queryForObject("select taxa_estimada from pedido where id=?::uuid",BigDecimal.class,o.pedidoId()));
        pedidos.cancelar(cliente,UUID.fromString(o.pedidoId()));
        assertEquals("PENDENTE",fidelidade.consultarConta(cliente.toString()).resgates().get(resgate).estado().name());
        assertEquals(PlanoRecorrente.Estado.ATIVO,controles.consultar(cliente.toString(),id).estado());
    }
    @Test void recompensaDeOutroClienteNaoPodeSerEscolhida() {
        String id = plano("50.00");
        assertThrows(RegraDeRecorrenciaException.class, () -> real.escolherResgate(cliente,id,UUID.randomUUID().toString()));
        assertNull(real.situacao(cliente,id).orElseThrow().resgateId());
    }
}
