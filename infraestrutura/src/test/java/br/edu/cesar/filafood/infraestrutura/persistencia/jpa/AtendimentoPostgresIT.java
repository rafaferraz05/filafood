package br.edu.cesar.filafood.infraestrutura.persistencia.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoClienteServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoDoCliente;
import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.atendimento.Unidade;
import br.edu.cesar.filafood.dominio.estoque.EstadoDoPedido;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.atendimento.FuncionarioJpa;
import br.edu.cesar.filafood.infraestrutura.persistencia.jpa.atendimento.UnidadeJpa;

class AtendimentoPostgresIT {

    private static SessionFactory fabrica;
    private static PostgreSQLContainer<?> postgres;

    private final UUID unidadeId = UUID.randomUUID();
    private final UUID clienteId = UUID.randomUUID();
    private final UUID pedidoId = UUID.randomUUID();
    private final UUID produtoId = UUID.randomUUID();

    @BeforeAll
    static void migrarEValidar() {
        String url = System.getenv("FILAFOOD_IT_JDBC_URL");
        String usuario = System.getenv("FILAFOOD_IT_DB_USER");
        String senha = System.getenv("FILAFOOD_IT_DB_PASSWORD");
        if (url == null) {
            postgres = new PostgreSQLContainer<>("postgres:16-alpine");
            postgres.start();
            url = postgres.getJdbcUrl();
            usuario = postgres.getUsername();
            senha = postgres.getPassword();
        }
        Flyway.configure().dataSource(url, usuario, senha)
                .locations("classpath:db/migration").load().migrate();

        fabrica = new Configuration()
                .addAnnotatedClass(UnidadeJpa.class)
                .addAnnotatedClass(FuncionarioJpa.class)
                .addAnnotatedClass(PedidoJpa.class)
                .addAnnotatedClass(ItemPedidoJpa.class)
                .addAnnotatedClass(ProdutoJpa.class)
                .setProperty("hibernate.connection.url", url)
                .setProperty("hibernate.connection.username", usuario)
                .setProperty("hibernate.connection.password", senha)
                .setProperty("hibernate.hbm2ddl.auto", "validate")
                .buildSessionFactory();
    }

    @AfterAll
    static void fechar() {
        try {
            if (fabrica != null) {
                fabrica.close();
            }
        } finally {
            if (postgres != null) {
                postgres.close();
            }
        }
    }

    @BeforeEach
    void registrarPedidoEnviado() {
        Unidade unidade = new Unidade(unidadeId.toString(), "Unidade", "Boa Viagem", "");
        Pedido pedido = new Pedido(pedidoId.toString(), clienteId.toString());
        pedido.editarDados("Cliente", "Rua dos Navegantes, 100", "Boa Viagem");
        pedido.adicionar(produtoId.toString(), 2);
        pedido.enviar(List.of(unidade));

        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            sessao.persist(new ProdutoJpa(produtoId, unidadeId, "Hambúrguer", new BigDecimal("22.00"), "ATIVO"));
            List<PedidoDoCliente.Item> itens = List.of(new PedidoDoCliente.Item(produtoId.toString(), "Hambúrguer", 2));
            new PedidoDoClienteRepositorioJpa(sessao, pedidos(sessao)).registrar(pedido, new BigDecimal("44.00"), itens);
            sessao.getTransaction().commit();
        }
    }

    @Test
    void isolaHistoricoEDetalhePeloClienteELeComposicaoPersistida() {
        try (Session sessao = fabrica.openSession()) {
            sessao.beginTransaction();
            var repositorio = new PedidoDoClienteRepositorioJpa(sessao, pedidos(sessao));

            assertEquals(List.of(pedidoId), repositorio.historico(clienteId).stream().map(PedidoDoCliente::id).toList());
            PedidoDoCliente pedido = repositorio.porId(clienteId, pedidoId).orElseThrow();
            assertEquals(unidadeId, pedido.unidadeId());
            assertEquals(List.of(new PedidoDoCliente.Item(produtoId.toString(), "Hambúrguer", 2)), pedido.itens());

            UUID outroCliente = UUID.randomUUID();
            assertTrue(repositorio.historico(outroCliente).isEmpty());
            assertTrue(repositorio.porId(outroCliente, pedidoId).isEmpty());
            assertTrue(repositorio.estadoParaAlterar(outroCliente, pedidoId).isEmpty());
            sessao.getTransaction().commit();
        }
    }

    @Test
    void preparoAguardaOLockDoClienteEVePedidoCanceladoDepoisDoCommit() {
        try (Session cliente = fabrica.openSession(); Session cozinha = fabrica.openSession()) {
            cliente.beginTransaction();
            cancelar(cliente);
            cozinha.beginTransaction();
            cozinha.createNativeMutationQuery("set local lock_timeout = '500ms'").executeUpdate();
            var preparo = new PedidoJpaAdapter(pedidos(cozinha));

            // A transação do cliente ainda detém o lock. 55P03 é lock_not_available no PostgreSQL.
            RuntimeException erro = assertThrows(RuntimeException.class, () -> preparo.porIdParaAlterar(pedidoId.toString()));
            assertTrue(temEstadoSql(erro, "55P03"), erro::toString);
            cozinha.getTransaction().rollback();
            cliente.getTransaction().commit();

            cozinha.beginTransaction();
            assertEquals(EstadoDoPedido.CANCELADO, preparo.porIdParaAlterar(pedidoId.toString()).estado());
            cozinha.getTransaction().commit();
        }
    }

    @Test
    void clienteNaoCancelaQuandoOPreparoConfirmaPrimeiro() {
        try (Session cozinha = fabrica.openSession(); Session cliente = fabrica.openSession()) {
            cozinha.beginTransaction();
            var preparo = new PedidoJpaAdapter(pedidos(cozinha));
            assertEquals(EstadoDoPedido.ENVIADO, preparo.porIdParaAlterar(pedidoId.toString()).estado());
            preparo.marcarEmPreparo(pedidoId.toString());
            cozinha.getTransaction().commit();

            cliente.beginTransaction();
            RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> cancelar(cliente));
            assertEquals("o cliente só pode cancelar pedido enviado antes do preparo", erro.getMessage());
            cliente.getTransaction().rollback();
        }
    }

    private void cancelar(Session sessao) {
        var repositorio = new PedidoDoClienteRepositorioJpa(sessao, pedidos(sessao));
        new PedidoClienteServicoAplicacao(repositorio, null, null).cancelar(clienteId, pedidoId);
    }

    private static PedidoJpaRepository pedidos(Session sessao) {
        return new JpaRepositoryFactory(sessao).getRepository(PedidoJpaRepository.class);
    }

    private static boolean temEstadoSql(Throwable erro, String estadoSql) {
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql && estadoSql.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
