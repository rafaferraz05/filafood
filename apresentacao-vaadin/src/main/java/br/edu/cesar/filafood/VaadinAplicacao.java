package br.edu.cesar.filafood;

import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeDoPedidoServicoAplicacao;

import static org.springframework.boot.SpringApplication.run;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeRepositorioAplicacao;
import br.edu.cesar.filafood.aplicacao.avaliacao.AvaliacaoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.avaliacao.NomesDosProdutos;
import br.edu.cesar.filafood.aplicacao.cupom.CentroDaZonaDaRegiao;
import br.edu.cesar.filafood.aplicacao.cupom.CoordenadaDaRegiao;
import br.edu.cesar.filafood.aplicacao.cupom.CupomServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.cupom.PedidoComCupomRepositorio;
import br.edu.cesar.filafood.aplicacao.cupom.PedidoComCupomServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.cupom.PedidosDaUnidadeServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.cupom.PreparoQueLiberaOCupom;
import br.edu.cesar.filafood.aplicacao.retirada.ClientesDosPedidos;
import br.edu.cesar.filafood.aplicacao.retirada.RetiradaServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.vendas.VendasServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.preparo.ConfiguracaoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.preparo.EstacaoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.preparo.FilaDePreparoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.preparo.PainelDoGestorServicoAplicacao;
import br.edu.cesar.filafood.dominio.avaliacao.AvaliacaoRepositorio;
import br.edu.cesar.filafood.dominio.avaliacao.AvaliacaoServico;
import br.edu.cesar.filafood.dominio.avaliacao.PedidoDaAvaliacao;
import br.edu.cesar.filafood.dominio.cardapio.ProdutosDoCardapio;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomRepositorio;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomServico;
import br.edu.cesar.filafood.dominio.cupom.uso.AplicacaoDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupomRepositorio;
import br.edu.cesar.filafood.dominio.retirada.RetiradaRepositorio;
import br.edu.cesar.filafood.dominio.retirada.RetiradaServico;
import br.edu.cesar.filafood.dominio.vendas.ConfiguracaoDoRelatorioRepositorio;
import br.edu.cesar.filafood.dominio.vendas.FuncionariosDaUnidade;
import br.edu.cesar.filafood.dominio.vendas.PedidosContados;
import br.edu.cesar.filafood.dominio.vendas.RelatorioRepositorio;
import br.edu.cesar.filafood.dominio.vendas.VendasServico;
import br.edu.cesar.filafood.dominio.preparo.atraso.AlertaRepositorio;
import br.edu.cesar.filafood.dominio.preparo.atraso.VigilanciaDeAtraso;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoRepositorio;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoServico;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoRepositorio;
import br.edu.cesar.filafood.dominio.preparo.estacao.EstacaoServico;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;
import br.edu.cesar.filafood.dominio.preparo.prazo.RecebimentoNaCozinha;

import br.edu.cesar.filafood.aplicacao.entrega.despacho.DespachoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.entrega.entrega.EntregaServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.entrega.entregador.EntregadorServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.entrega.evento.OuvinteDeEventosDeEntrega;
import br.edu.cesar.filafood.aplicacao.entrega.evento.PedidoDaEntregaListener;
import br.edu.cesar.filafood.aplicacao.entrega.evento.PublicadorDeEventos;
import br.edu.cesar.filafood.aplicacao.entrega.pedido.PedidoDaEntregaRepositorioAplicacao;
import br.edu.cesar.filafood.aplicacao.entrega.zona.ZonaServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.ficha.FichaServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.insumo.InsumoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.movimentacao.BaixaDoPreparoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.movimentacao.DevolucaoDoPreparoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.movimentacao.EntradaDeInsumoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.pedido.PedidoRepositorioAplicacao;
import br.edu.cesar.filafood.aplicacao.estoque.preparo.PreparoServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.cardapio.CardapioParaOEstoque;
import br.edu.cesar.filafood.aplicacao.estoque.produto.ProdutoRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.entrega.despacho.Despacho;
import br.edu.cesar.filafood.dominio.entrega.despacho.MenorCargaMaisAntiga;
import br.edu.cesar.filafood.dominio.entrega.despacho.PoliticaDeEscolhaDeEntregador;
import br.edu.cesar.filafood.dominio.entrega.entregador.EntregadorRepositorio;
import br.edu.cesar.filafood.dominio.entrega.entregador.EntregadorServico;
import br.edu.cesar.filafood.dominio.entrega.entrega.EntregaRepositorio;
import br.edu.cesar.filafood.dominio.entrega.zona.EscolhaDaZona;
import br.edu.cesar.filafood.dominio.entrega.zona.PoliticaDeTaxa;
import br.edu.cesar.filafood.dominio.entrega.zona.PoliticaDeTaxaPorZona;
import br.edu.cesar.filafood.dominio.entrega.zona.ZonaDeEntregaRepositorio;
import br.edu.cesar.filafood.dominio.entrega.zona.ZonaDeEntregaServico;
import br.edu.cesar.filafood.dominio.estoque.ficha.FichaTecnicaRepositorio;
import br.edu.cesar.filafood.dominio.estoque.ficha.FichaTecnicaServico;
import br.edu.cesar.filafood.dominio.estoque.insumo.InsumoRepositorio;
import br.edu.cesar.filafood.dominio.estoque.insumo.InsumoServico;
import br.edu.cesar.filafood.dominio.estoque.reposicao.ConsumoMedioSobrePrazoEEstoqueMinimo;
import br.edu.cesar.filafood.dominio.estoque.reposicao.PoliticaDeReposicao;
import br.edu.cesar.filafood.aplicacao.entrega.evento.BarramentoDeEventosSimples;

/**
 * Composition root do FilaFood: o único lugar com Spring, JPA e Vaadin.
 *
 * <p>Como no modelo de referência do professor, os serviços de domínio e de aplicação não têm
 * anotação de componente: são instanciados aqui, recebendo as portas que a infraestrutura
 * implementa. Assim a fiação inteira — repositório → serviço → serviço de aplicação → tela — cabe
 * neste arquivo.
 */
@SpringBootApplication
@EnableScheduling
public class VaadinAplicacao {

    /**
     * Relógio das F10 e F11, no fuso das unidades: prazos, validade do cupom e o dia dos pedidos. Não é
     * um bean para não mudar o construtor que o Spring escolhe nos serviços de outras funcionalidades.
     */
    static final Clock RELOGIO = Clock.system(ZoneId.of("America/Recife"));

    @Bean
    public InsumoServico insumoServico(InsumoRepositorio repositorio) {
        return new InsumoServico(repositorio);
    }

    @Bean
    public FichaTecnicaServico fichaTecnicaServico(FichaTecnicaRepositorio repositorio) {
        return new FichaTecnicaServico(repositorio);
    }

    @Bean
    public PoliticaDeReposicao politicaDeReposicao() {
        return new ConsumoMedioSobrePrazoEEstoqueMinimo();
    }

    @Bean
    public InsumoServicoAplicacao insumoServicoAplicacao(InsumoServico insumos,
            PoliticaDeReposicao politica) {
        return new InsumoServicoAplicacao(insumos, politica);
    }

    /** F6 → F1: a ficha técnica e o preparo leem os produtos do cardápio (substitui o catálogo de referência do ADR 0011). */
    @Bean
    public ProdutoRepositorioAplicacao catalogoDoEstoque(ProdutosDoCardapio produtos) {
        return new CardapioParaOEstoque(produtos, RELOGIO);
    }

    @Bean
    public FichaServicoAplicacao fichaServicoAplicacao(ProdutoRepositorioAplicacao catalogo,
            FichaTecnicaRepositorio fichas, FichaTecnicaServico fichaServico, InsumoServico insumos) {
        return new FichaServicoAplicacao(catalogo, fichas, fichaServico, insumos);
    }

    @Bean
    public EntradaDeInsumoServicoAplicacao entradaDeInsumoServicoAplicacao(InsumoRepositorio insumos) {
        return new EntradaDeInsumoServicoAplicacao(insumos);
    }

    @Bean
    public BaixaDoPreparoServicoAplicacao baixaDoPreparoServicoAplicacao(InsumoRepositorio insumos,
            PedidoRepositorioAplicacao pedidos, FichaTecnicaRepositorio fichas) {
        return new BaixaDoPreparoServicoAplicacao(insumos, pedidos, fichas);
    }

    @Bean
    public DevolucaoDoPreparoServicoAplicacao devolucaoDoPreparoServicoAplicacao(InsumoRepositorio insumos,
            PedidoRepositorioAplicacao pedidos) {
        return new DevolucaoDoPreparoServicoAplicacao(insumos, pedidos);
    }

    /**
     * O preparo da F1 é registrado já com a consequência da F10 RN 6: recusa da baixa e cancelamento
     * com devolução liberam o uso do cupom ({@link PreparoQueLiberaOCupom}).
     */
    @Bean
    public PreparoServicoAplicacao preparoServicoAplicacao(PedidoRepositorioAplicacao pedidos,
            FichaTecnicaRepositorio fichas, ProdutoRepositorioAplicacao catalogo,
            BaixaDoPreparoServicoAplicacao baixa, DevolucaoDoPreparoServicoAplicacao devolucao,
            DespachoServicoAplicacao despacho, PedidoDaEntregaRepositorioAplicacao pedidosDaEntrega,
            AplicacaoDoCupom cupons, RetiradaServicoAplicacao retiradas,
            FidelidadeDoPedidoServicoAplicacao fidelidade) {
        return new PreparoQueLiberaOCupom(pedidos, fichas, catalogo, baixa, devolucao,
                pedidoId -> {
                    if (pedidosDaEntrega.podeCriarEntregaAoConcluir(pedidoId)) {
                        despacho.criarEntregaDoPedido(pedidoId);
                    }
                    // F14 RN 2: o pedido de retirada concluído entra na lista de chamada.
                    retiradas.pedidoConcluido(pedidoId);
                }, cupons, RELOGIO, fidelidade);
    }

    // ----- F2: entrega --------------------------------------------------------------------

    @Bean
    public EntregadorServico entregadorServico(EntregadorRepositorio repositorio) {
        return new EntregadorServico(repositorio);
    }

    @Bean
    public ZonaDeEntregaServico zonaDeEntregaServico(ZonaDeEntregaRepositorio repositorio) {
        return new ZonaDeEntregaServico(repositorio);
    }

    @Bean
    public EscolhaDaZona escolhaDaZona() {
        return new EscolhaDaZona();
    }

    @Bean
    public PoliticaDeTaxa politicaDeTaxa() {
        return new PoliticaDeTaxaPorZona();
    }

    @Bean
    public PoliticaDeEscolhaDeEntregador politicaDeEscolhaDeEntregador() {
        return new MenorCargaMaisAntiga();
    }

    @Bean
    public Despacho despacho(PoliticaDeEscolhaDeEntregador escolha, PoliticaDeTaxa taxa) {
        return new Despacho(escolha, taxa);
    }

    @Bean
    public PublicadorDeEventos publicadorDeEventos(List<OuvinteDeEventosDeEntrega> ouvintes) {
        return new BarramentoDeEventosSimples(ouvintes);
    }

    @Bean
    public PedidoDaEntregaListener pedidoDaEntregaListener(PedidoDaEntregaRepositorioAplicacao pedidos) {
        return new PedidoDaEntregaListener(pedidos);
    }

    @Bean
    public EntregadorServicoAplicacao entregadorServicoAplicacao(EntregadorServico entregadores) {
        return new EntregadorServicoAplicacao(entregadores);
    }

    @Bean
    public ZonaServicoAplicacao zonaServicoAplicacao(ZonaDeEntregaServico zonas, PoliticaDeTaxa taxa) {
        return new ZonaServicoAplicacao(zonas, taxa);
    }

    @Bean
    public DespachoServicoAplicacao despachoServicoAplicacao(EntregaRepositorio entregas,
            EntregadorRepositorio entregadores, ZonaDeEntregaRepositorio zonas,
            PedidoDaEntregaRepositorioAplicacao pedidos, Despacho despacho, EscolhaDaZona escolhaDaZona,
            PublicadorDeEventos eventos) {
        return new DespachoServicoAplicacao(entregas, entregadores, zonas, pedidos, despacho, escolhaDaZona,
                eventos);
    }

    @Bean
    public EntregaServicoAplicacao entregaServicoAplicacao(EntregaRepositorio entregas,
            EntregadorRepositorio entregadores, PedidoDaEntregaRepositorioAplicacao pedidos,
            PublicadorDeEventos eventos) {
        return new EntregaServicoAplicacao(entregas, entregadores, pedidos, eventos);
    }

    // ----- F10: pedido com cupom de desconto e cálculo do total -----------------------------

    @Bean
    public CupomServico cupomServico(CupomRepositorio cupons) {
        return new CupomServico(cupons);
    }

    @Bean
    public AplicacaoDoCupom aplicacaoDoCupom(CupomRepositorio cupons, UsoDoCupomRepositorio usos) {
        return new AplicacaoDoCupom(cupons, usos);
    }

    @Bean
    public CupomServicoAplicacao cupomServicoAplicacao(CupomServico cupons, UsoDoCupomRepositorio usos,
            UnidadeRepositorioAplicacao unidades) {
        return new CupomServicoAplicacao(cupons, usos, unidades, RELOGIO);
    }

    @Bean
    public CoordenadaDaRegiao coordenadaDaRegiao(UnidadeRepositorioAplicacao unidades, ZonaDeEntregaRepositorio zonas) {
        return new CentroDaZonaDaRegiao(unidades, zonas);
    }

    @Bean
    public PedidoComCupomServicoAplicacao pedidoComCupomServicoAplicacao(ProdutosDoCardapio produtos,
            FichaTecnicaRepositorio fichas, ConfiguracaoRepositorio configuracoes, ZonaDeEntregaRepositorio zonas,
            EscolhaDaZona escolhaDaZona, PoliticaDeTaxa politicaDeTaxa, CoordenadaDaRegiao coordenadas,
            AplicacaoDoCupom cupons, PedidoComCupomRepositorio pedidos, RecebimentoNaCozinha cozinha,
            PedidoNaCozinhaRepositorio pedidosNaCozinha, EntregaRepositorio entregas) {
        return new PedidoComCupomServicoAplicacao(produtos, fichas, configuracoes, zonas, escolhaDaZona, politicaDeTaxa,
                coordenadas, cupons, pedidos, cozinha, pedidosNaCozinha, entregas, RELOGIO);
    }

    @Bean
    public PedidosDaUnidadeServicoAplicacao pedidosDaUnidadeServicoAplicacao(PedidoComCupomRepositorio pedidos,
            PedidoComCupomServicoAplicacao detalhes, PreparoServicoAplicacao preparo, AplicacaoDoCupom cupons,
            FidelidadeDoPedidoServicoAplicacao fidelidade) {
        return new PedidosDaUnidadeServicoAplicacao(pedidos, detalhes, preparo, cupons, RELOGIO, fidelidade);
    }

    // ----- F11: fila de preparo na cozinha e prazo prometido -------------------------------

    @Bean
    public EstacaoServico estacaoServico(EstacaoRepositorio estacoes, PedidoNaCozinhaRepositorio pedidos) {
        return new EstacaoServico(estacoes, pedidos);
    }

    @Bean
    public ConfiguracaoServico configuracaoServico(ConfiguracaoRepositorio configuracoes, EstacaoRepositorio estacoes) {
        return new ConfiguracaoServico(configuracoes, estacoes);
    }

    @Bean
    public RecebimentoNaCozinha recebimentoNaCozinha(ConfiguracaoRepositorio configuracoes, EstacaoRepositorio estacoes,
            PedidoNaCozinhaRepositorio pedidos) {
        return new RecebimentoNaCozinha(configuracoes, estacoes, pedidos);
    }

    @Bean
    public VigilanciaDeAtraso vigilanciaDeAtraso(AlertaRepositorio alertas) {
        return new VigilanciaDeAtraso(alertas);
    }

    @Bean
    public EstacaoServicoAplicacao estacaoServicoAplicacao(EstacaoServico estacoes, PedidoNaCozinhaRepositorio pedidos) {
        return new EstacaoServicoAplicacao(estacoes, pedidos);
    }

    @Bean
    public ConfiguracaoServicoAplicacao configuracaoServicoAplicacao(ConfiguracaoServico configuracoes,
            EstacaoRepositorio estacoes, ProdutosDoCardapio produtos, FichaTecnicaRepositorio fichas) {
        return new ConfiguracaoServicoAplicacao(configuracoes, estacoes, produtos, fichas);
    }

    @Bean
    public PainelDoGestorServicoAplicacao painelDoGestorServicoAplicacao(PedidoNaCozinhaRepositorio pedidos,
            EstacaoRepositorio estacoes, AlertaRepositorio alertas, VigilanciaDeAtraso vigilancia) {
        return new PainelDoGestorServicoAplicacao(pedidos, estacoes, alertas, vigilancia, RELOGIO);
    }

    @Bean
    public FilaDePreparoServicoAplicacao filaDePreparoServicoAplicacao(PedidoNaCozinhaRepositorio pedidos,
            PreparoServicoAplicacao preparo, PainelDoGestorServicoAplicacao painel) {
        return new FilaDePreparoServicoAplicacao(pedidos, preparo, painel, RELOGIO);
    }

    // ----- F12 avaliação, F13 painel de vendas e F14 retirada com senha -----------------------

    @Bean
    public AvaliacaoServico avaliacaoServico(AvaliacaoRepositorio avaliacoes, PedidoDaAvaliacao pedidos) {
        return new AvaliacaoServico(avaliacoes, pedidos, RELOGIO);
    }

    @Bean
    public AvaliacaoServicoAplicacao avaliacaoServicoAplicacao(AvaliacaoServico avaliacoes,
            AvaliacaoRepositorio repositorio, NomesDosProdutos produtos) {
        return new AvaliacaoServicoAplicacao(avaliacoes, repositorio, produtos);
    }

    @Bean
    public VendasServico vendasServico(PedidosContados pedidos, FuncionariosDaUnidade funcionarios,
            ConfiguracaoDoRelatorioRepositorio configuracoes, RelatorioRepositorio relatorios) {
        return new VendasServico(pedidos, funcionarios, configuracoes, relatorios, RELOGIO);
    }

    @Bean
    public VendasServicoAplicacao vendasServicoAplicacao(VendasServico vendas) {
        return new VendasServicoAplicacao(vendas);
    }

    @Bean
    public RetiradaServico retiradaServico(RetiradaRepositorio retiradas) {
        return new RetiradaServico(retiradas, RELOGIO);
    }

    @Bean
    public RetiradaServicoAplicacao retiradaServicoAplicacao(RetiradaServico retiradas,
            RetiradaRepositorio repositorio, ClientesDosPedidos clientes,
            FidelidadeDoPedidoServicoAplicacao fidelidade) {
        return new RetiradaServicoAplicacao(retiradas, repositorio, clientes, RELOGIO, fidelidade);
    }

    public static void main(String[] args) {
        run(VaadinAplicacao.class, args);
    }
}
