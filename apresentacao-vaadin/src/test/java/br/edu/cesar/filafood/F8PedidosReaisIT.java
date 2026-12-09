package br.edu.cesar.filafood;

import java.math.BigDecimal;
import java.sql.DriverManager;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoClienteServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.fidelidade.*;
import br.edu.cesar.filafood.aplicacao.estoque.preparo.PreparoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.entrega.despacho.DespachoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.entrega.entrega.EntregaServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.cupom.PedidosDaUnidadeServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.retirada.RetiradaServicoAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import br.edu.cesar.filafood.dominio.fidelidade.Resgate;
import br.edu.cesar.filafood.dominio.entrega.entrega.MotivoDaFalha;
import static org.junit.jupiter.api.Assertions.*;

/** Serviços reais, proxies Spring, Flyway e PostgreSQL. Cada execução usa schema exclusivo. */
@EnabledIfEnvironmentVariable(named = "F8_TEST_JDBC_URL", matches = ".+")
class F8PedidosReaisIT {
    static final String SCHEMA = "f8_real_" + UUID.randomUUID().toString().replace("-", "");
    static final String UNIDADE = "00000000-0000-0000-0000-000000000001";
    static final String PRODUTO = "00000000-0000-0000-0000-000000000301";
    static final String PAO = "00000000-0000-0000-0000-000000000101";
    static String url, user, password;

    static ConfigurableApplicationContext contexto;
    TransactionStatus transacao;
    @BeforeAll static void banco() throws Exception {
        url = System.getenv("F8_TEST_JDBC_URL");
        user = System.getenv().getOrDefault("F8_TEST_DB_USER", "postgres");
        password = System.getenv().getOrDefault("F8_TEST_DB_PASSWORD", "");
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
        contexto = new SpringApplicationBuilder(VaadinAplicacao.class).web(WebApplicationType.NONE)
                .profiles("f8-it").properties(propriedades).run();
    }

    @AfterAll static void limpar() throws Exception {
        if (contexto != null) contexto.close();
        if (url != null) try (var c = DriverManager.getConnection(url, user, password); var s = c.createStatement()) {
            s.execute("drop schema " + SCHEMA + " cascade");
        }
    }

    @Autowired PedidoClienteServicoAplicacao pedidos;
    @Autowired FidelidadeServicoAplicacao fidelidade;
    @Autowired FidelidadeDoPedidoServicoAplicacao integracao;
    @Autowired PreparoServicoAplicacao preparo;
    @Autowired DespachoServicoAplicacao despacho;
    @Autowired EntregaServicoAplicacao entregas;
    @Autowired PedidosDaUnidadeServicoAplicacao gestor;
    @Autowired RetiradaServicoAplicacao retiradas;
    @Autowired DataSource dataSource;
    @Autowired jakarta.persistence.EntityManager em;
    JdbcTemplate sql;
    UUID cliente;

    @BeforeEach void preparar() {
        contexto.getAutowireCapableBeanFactory().autowireBean(this);
        transacao = contexto.getBean(PlatformTransactionManager.class).getTransaction(new DefaultTransactionDefinition());
        sql = new JdbcTemplate(dataSource); cliente = UUID.randomUUID();
    }
    @AfterEach void desfazer() {
        if (transacao != null) contexto.getBean(PlatformTransactionManager.class).rollback(transacao);
    }
    Pedido rascunho(boolean retirada, int quantidade) {
        var p = new Pedido(UUID.randomUUID().toString(), cliente.toString());
        p.editarDados("Cliente F8", "Rua teste, 100", "Boa Viagem");
        p.escolherRetirada(retirada); p.adicionar(PRODUTO, quantidade); return p;
    }
    String enviar(boolean retirada, String cupom, String resgate, int quantidade) {
        String id = pedidos.enviar(cliente, rascunho(retirada, quantidade), cupom, resgate).toString();
        if (transacao != null) em.flush();
        return id;
    }
    void concluirPreparo(String p) { assertTrue(preparo.iniciar(p).isEmpty()); preparo.concluir(p); }
    String entrega(String p) {
        if (transacao != null) em.flush();
        return sql.queryForObject("select id::text from entrega where pedido_id=?::uuid order by tentativa desc limit 1", String.class, p);
    }
    void entregar(String p) {
        concluirPreparo(p); String e = entrega(p);
        despachar(e); entregas.registrarRetirada(e); entregas.registrarEntrega(e, "Cliente F8");
    }
    void despachar(String e) {
        if ("AGUARDANDO".equals(sql.queryForObject("select estado from entrega where id=?::uuid", String.class, e)))
            assertTrue(despacho.despachar(e));
    }
    String resgatar() {
        String inicial = enviar(false, "", null, 2); entregar(inicial);
        String recompensa = fidelidade.cadastrarRecompensa("Clássico grátis", PRODUTO, 1, 20, true);
        String id = UUID.randomUUID().toString(); fidelidade.resgatar(cliente.toString(), id, recompensa); return id;
    }
    Resgate resgate(String id) { return fidelidade.consultarConta(cliente.toString()).resgates().get(id); }

    @Test void creditoSoAposEntregaComDescontoSemTaxaEReplayIdempotente() {
        String p = enviar(false, "FILA10", null, 2);
        assertEquals(0, fidelidade.consultarConta(cliente.toString()).saldo());
        concluirPreparo(p); integracao.confirmarRecebimento(p);
        assertEquals(0, fidelidade.consultarConta(cliente.toString()).saldo());
        String e = entrega(p); despachar(e);
        entregas.registrarRetirada(e); entregas.registrarEntrega(e, "Ana");
        integracao.confirmarRecebimento(p);
        BigDecimal pago = sql.queryForObject("select valor from pedido where id=?::uuid", BigDecimal.class, p);
        assertEquals(45, pago.intValue());
        assertEquals(45, fidelidade.consultarConta(cliente.toString()).saldo());
        assertEquals(1, fidelidade.consultarConta(cliente.toString()).extrato().size());
        assertEquals(0, fidelidade.consultarConta(UUID.randomUUID().toString()).saldo());
    }

    @Test void recompensaMesmoProdutoTemLinhaGratuitaCozinhaEstoqueEEntrega() {
        String r = resgatar(); long antes = fidelidade.consultarConta(cliente.toString()).saldo();
        String p = enviar(false, "", r, 1);
        assertEquals(Resgate.Estado.VINCULADO, resgate(r).estado());
        assertEquals(2, sql.queryForObject("select sum(quantidade) from item_pedido where pedido_id=?::uuid", Integer.class, p));
        assertEquals(1, sql.queryForObject("select count(*) from item_pedido where pedido_id=?::uuid and preco_unitario=0", Integer.class, p));
        assertEquals(new BigDecimal("27.90"), sql.queryForObject("select valor from pedido where id=?::uuid", BigDecimal.class, p));
        assertEquals(2, sql.queryForObject("select sum(quantidade) from item_preparo where pedido_id=?::uuid", Integer.class, p));
        entregar(p);
        assertEquals(Resgate.Estado.ENTREGUE, resgate(r).estado());
        assertEquals(antes + 27, fidelidade.consultarConta(cliente.toString()).saldo());
        // A baixa soma o item pago e o gratuito pela mesma ficha técnica.
        assertEquals(new BigDecimal("2.000"), sql.queryForObject("select sum(quantidade) from movimentacao_estoque where origem=? and insumo_id=?::uuid and tipo='SAIDA'", BigDecimal.class, p, PAO));
    }

    @Test void cancelarPeloClienteLiberaParaOutroPedidoSemDevolverPontos() {
        String r = resgatar(); long antes = fidelidade.consultarConta(cliente.toString()).saldo();
        String p = enviar(false, "", r, 1); pedidos.cancelar(cliente, UUID.fromString(p));
        assertEquals(Resgate.Estado.PENDENTE, resgate(r).estado());
        assertEquals(antes, fidelidade.consultarConta(cliente.toString()).saldo());
        String novo = enviar(false, "", r, 1);
        assertEquals(novo, resgate(r).pedidoId());
    }

    @Test void gestorLiberaResgateAoCancelarEnviado() {
        String r = resgatar(); String p = enviar(false, "", r, 1);
        gestor.cancelar(p, "Cancelamento de teste"); assertEquals(Resgate.Estado.PENDENTE, resgate(r).estado());
    }

    @Test void cancelarPreparoDevolveEstoqueDaRecompensaELiberaResgate() {
        String r = resgatar(); String p = enviar(false, "", r, 1);
        assertTrue(preparo.iniciar(p).isEmpty());
        preparo.cancelar(p);
        assertEquals(Resgate.Estado.PENDENTE, resgate(r).estado());
        em.flush();
        assertEquals(new BigDecimal("2.000"), sql.queryForObject("select sum(quantidade) from movimentacao_estoque where origem=? and insumo_id=?::uuid and motivo='DEVOLUCAO'", BigDecimal.class, p, PAO));
    }

    @Test void faltaDeEstoqueLiberaRecompensaSemCredito() {
        String r = resgatar(); long antes = fidelidade.consultarConta(cliente.toString()).saldo();
        String p = enviar(false, "", r, 100000);
        assertTrue(preparo.iniciar(p).isPresent());
        assertEquals(Resgate.Estado.PENDENTE, resgate(r).estado());
        assertEquals(antes, fidelidade.consultarConta(cliente.toString()).saldo());
    }

    @Test void falhaTemporariaMantemVinculoEDefinitivaLibera() {
        String r = resgatar(); String p = enviar(false, "", r, 1); concluirPreparo(p);
        String e = entrega(p); despachar(e); entregas.registrarRetirada(e);
        entregas.registrarFalha(e, MotivoDaFalha.AUSENCIA_DO_CLIENTE, "Cliente ausente");
        assertEquals(Resgate.Estado.VINCULADO, resgate(r).estado());
        String segunda = entrega(p); despachar(segunda); entregas.registrarRetirada(segunda);
        entregas.registrarFalha(segunda, MotivoDaFalha.AUSENCIA_DO_CLIENTE, "Ausente novamente");
        assertEquals(Resgate.Estado.PENDENTE, resgate(r).estado());
    }

    @Test void retiradaCreditaEConcluiResgateSomenteAoEntregarSenha() {
        String r = resgatar(); long antes = fidelidade.consultarConta(cliente.toString()).saldo();
        String p = enviar(true, "", r, 1); concluirPreparo(p);
        assertEquals(antes, fidelidade.consultarConta(cliente.toString()).saldo());
        String senha = retiradas.senhaDoPedido(p).orElseThrow().senha();
        retiradas.entregar(UNIDADE, senha, "funcionario-teste");
        assertEquals(antes + 27, fidelidade.consultarConta(cliente.toString()).saldo());
        assertEquals(Resgate.Estado.ENTREGUE, resgate(r).estado());
    }

    @Test void retiradaRemovidaLiberaResgate() {
        String r = resgatar(); String p = enviar(true, "", r, 1); concluirPreparo(p);
        retiradas.remover(UNIDADE, retiradas.senhaDoPedido(p).orElseThrow().senha(), "funcionario-teste");
        assertEquals(Resgate.Estado.PENDENTE, resgate(r).estado());
    }

    @Test void outroClienteNaoPodeUsarResgate() {
        String r = resgatar(); UUID dono = cliente; cliente = UUID.randomUUID();
        var pedido = rascunho(false, 1);
        assertThrows(br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException.class,
                () -> pedidos.enviar(cliente, pedido, "", r));
        assertEquals(Resgate.Estado.PENDENTE, fidelidade.consultarConta(dono.toString()).resgates().get(r).estado());
    }

    @Test void falhaDepoisDoVinculoDesfazPedidoCupomItemGratuitoEResgate() {
        String r = resgatar();
        // Esgota a senha do dia para provocar uma recusa real da F14 depois de gravar o vínculo.
        sql.update("insert into retirada(id,pedido_id,unidade_id,dia,senha,estado) values (?,?,?,current_date,999,'AGUARDANDO_PREPARO')",
                UUID.randomUUID().toString(), UUID.randomUUID().toString(), UNIDADE);
        contexto.getBean(PlatformTransactionManager.class).commit(transacao); transacao = null;
        try {
            var pedido = rascunho(true, 2);
            assertThrows(br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException.class,
                    () -> pedidos.enviar(cliente, pedido, "FILA10", r));
            assertEquals(0, sql.queryForObject("select count(*) from pedido where id=?::uuid", Integer.class, pedido.id()));
            assertEquals(0, sql.queryForObject("select count(*) from uso_cupom where pedido_id=?::uuid", Integer.class, pedido.id()));
            assertEquals(0, sql.queryForObject("select count(*) from fidelidade_vinculo where pedido_id=?", Integer.class, pedido.id()));
            assertEquals(Resgate.Estado.PENDENTE, resgate(r).estado());
        } finally { sql.update("delete from retirada where unidade_id=? and senha=999", UNIDADE); }
    }

    @Test void doisEnviosConcorrentesNaoUsamOMesmoResgate() throws Exception {
        String r = resgatar();
        contexto.getBean(PlatformTransactionManager.class).commit(transacao); transacao = null;
        var inicio = new java.util.concurrent.CountDownLatch(1);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        java.util.concurrent.Callable<Boolean> enviar = () -> {
            assertTrue(inicio.await(5, java.util.concurrent.TimeUnit.SECONDS));
            try { enviar(false, "", r, 1); return true; }
            catch (br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException recusado) { return false; }
        };
        try {
            var a = pool.submit(enviar); var b = pool.submit(enviar); inicio.countDown();
            assertNotEquals(a.get(15, java.util.concurrent.TimeUnit.SECONDS), b.get(15, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(1, sql.queryForObject("select count(*) from fidelidade_vinculo where cliente_id=? and resgate_id=?", Integer.class, cliente.toString(), r));
            assertEquals(Resgate.Estado.VINCULADO, resgate(r).estado());
        } finally { pool.shutdownNow(); }
    }
}
