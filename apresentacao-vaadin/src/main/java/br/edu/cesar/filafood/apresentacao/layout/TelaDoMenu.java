package br.edu.cesar.filafood.apresentacao.layout;

import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.ADMINISTRADOR;
import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.CLIENTE;
import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.COZINHA;
import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.ENTREGADOR;
import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.GESTOR;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.RouterLink;

import br.edu.cesar.filafood.apresentacao.atendimento.funcionario.FuncionariosRota;
import br.edu.cesar.filafood.apresentacao.atendimento.pedido.MeuPedidoRota;
import br.edu.cesar.filafood.apresentacao.atendimento.pedido.MeusPedidosRota;
import br.edu.cesar.filafood.apresentacao.atendimento.unidade.UnidadesRota;
import br.edu.cesar.filafood.apresentacao.avaliacao.AvaliacoesDaUnidadeRota;
import br.edu.cesar.filafood.apresentacao.cardapio.CardapioRota;
import br.edu.cesar.filafood.apresentacao.compras.FornecedoresRota;
import br.edu.cesar.filafood.apresentacao.compras.OrdensDeCompraRota;
import br.edu.cesar.filafood.apresentacao.compras.SugestoesDeCompraRota;
import br.edu.cesar.filafood.apresentacao.cupom.CuponsRota;
import br.edu.cesar.filafood.apresentacao.cupom.PedidosDaUnidadeRota;
import br.edu.cesar.filafood.apresentacao.entrega.despacho.DespachoRota;
import br.edu.cesar.filafood.apresentacao.entrega.entregador.EntregadoresRota;
import br.edu.cesar.filafood.apresentacao.entrega.entrega.MinhasEntregasRota;
import br.edu.cesar.filafood.apresentacao.entrega.zona.ZonasTaxasRota;
import br.edu.cesar.filafood.apresentacao.estoque.ficha.FichaTecnicaRota;
import br.edu.cesar.filafood.apresentacao.estoque.inicio.InicioRota;
import br.edu.cesar.filafood.apresentacao.estoque.insumo.InsumosPesquisarRota;
import br.edu.cesar.filafood.apresentacao.estoque.preparo.PreparoRota;
import br.edu.cesar.filafood.apresentacao.fidelidade.FidelidadeRota;
import br.edu.cesar.filafood.apresentacao.fidelidade.RecompensasRota;
import br.edu.cesar.filafood.apresentacao.retirada.RetiradaRota;
import br.edu.cesar.filafood.apresentacao.vendas.PainelDeVendasRota;
import br.edu.cesar.filafood.apresentacao.vendas.RelatoriosSalvosRota;
import br.edu.cesar.filafood.apresentacao.preparo.EstacoesRota;
import br.edu.cesar.filafood.apresentacao.preparo.FilaDePreparoRota;
import br.edu.cesar.filafood.apresentacao.preparo.PainelDaCozinhaRota;
import br.edu.cesar.filafood.apresentacao.preparo.PreparoDosProdutosRota;

/**
 * Telas da topbar, com a ordem e os perfis que usam cada rota.
 */
public enum TelaDoMenu {

    INICIO("Trocar perfil", "", InicioRota.class),
    MEU_PEDIDO("Meu pedido", "meu-pedido", MeuPedidoRota.class, CLIENTE),
    MEUS_PEDIDOS("Meus pedidos", "meus-pedidos", MeusPedidosRota.class, CLIENTE),
    PLANOS("Meus planos", "meus-planos", br.edu.cesar.filafood.apresentacao.recorrencia.PlanosRecorrentesRota.class, CLIENTE),
    FIDELIDADE("Minha fidelidade", "fidelidade", FidelidadeRota.class, CLIENTE),
    UNIDADES("Unidades", "unidades", UnidadesRota.class, ADMINISTRADOR),
    FUNCIONARIOS("Funcionários", "funcionarios", FuncionariosRota.class, GESTOR),
    INSUMOS("Insumos", "insumos", InsumosPesquisarRota.class, GESTOR),
    FICHA_TECNICA("Ficha técnica", "ficha-tecnica", FichaTecnicaRota.class, GESTOR),
    CARDAPIO("Cardápio", "cardapio", CardapioRota.class, ADMINISTRADOR, GESTOR),
    FORNECEDORES("Fornecedores", "fornecedores", FornecedoresRota.class, GESTOR),
    COMPRAS("Compras", "compras", SugestoesDeCompraRota.class, GESTOR),
    ORDENS_DE_COMPRA("Ordens de compra", "ordens-de-compra", OrdensDeCompraRota.class, GESTOR),
    PREPARO("Preparo do pedido", "preparo", PreparoRota.class, COZINHA),
    FILA_DE_PREPARO("Fila de preparo", "fila-de-preparo", FilaDePreparoRota.class, COZINHA),
    ENTREGADORES("Entregadores", "entregadores", EntregadoresRota.class, GESTOR),
    ZONAS_TAXAS("Zonas e taxas", "zonas-taxas", ZonasTaxasRota.class, GESTOR),
    DESPACHO("Despacho e entregas", "despacho", DespachoRota.class, GESTOR),
    MINHAS_ENTREGAS("Minhas entregas", "minhas-entregas", MinhasEntregasRota.class, ENTREGADOR),
    RECOMPENSAS("Recompensas", "recompensas", RecompensasRota.class, GESTOR),
    CUPONS("Cupons", "cupons", CuponsRota.class, GESTOR),
    PEDIDOS_DA_UNIDADE("Pedidos", "pedidos", PedidosDaUnidadeRota.class, GESTOR),
    ESTACOES("Estações", "estacoes", EstacoesRota.class, GESTOR),
    PREPARO_DOS_PRODUTOS("Preparo dos produtos", "preparo-dos-produtos", PreparoDosProdutosRota.class, GESTOR),
    PAINEL_DA_COZINHA("Painel da cozinha", "painel-da-cozinha", PainelDaCozinhaRota.class, GESTOR),
    RETIRADA("Retirada de pedidos", "retirada", RetiradaRota.class, COZINHA),
    AVALIACOES("Avaliações", "avaliacoes", AvaliacoesDaUnidadeRota.class, GESTOR),
    PAINEL_DE_VENDAS("Painel de vendas", "painel-de-vendas", PainelDeVendasRota.class, GESTOR),
    RELATORIOS_DE_VENDAS("Relatórios de vendas", "relatorios-de-vendas", RelatoriosSalvosRota.class, GESTOR);

    private final String titulo;
    private final String rota;
    private final Class<? extends Component> view;
    private final List<PerfilDeNavegacao> perfis;

    TelaDoMenu(String titulo, String rota, Class<? extends Component> view, PerfilDeNavegacao... perfis) {
        this.titulo = titulo;
        this.rota = rota;
        this.view = view;
        this.perfis = List.of(perfis);
    }

    public String titulo() {
        return titulo;
    }

    public String rota() {
        return rota;
    }

    public Class<? extends Component> view() {
        return view;
    }

    boolean aparecePara(PerfilDeNavegacao perfil) {
        return this == INICIO || perfis.contains(perfil);
    }

    Optional<PerfilDeNavegacao> perfilPara(String chave) {
        return perfis.stream().filter(perfil -> perfil.chave().equals(chave)).findFirst()
                .or(() -> perfis.stream().findFirst());
    }

    RouterLink linkPara(PerfilDeNavegacao perfil) {
        RouterLink link = new RouterLink(titulo, view);
        if (perfis.size() > 1) {
            link.setQueryParameters(QueryParameters.simple(Map.of("perfil", perfil.chave())));
        }
        return link;
    }

    /** A tela atual é esta quando o caminho é exatamente a rota ou uma tela filha dela. */
    public boolean correspondeA(String caminho) {
        return rota.isEmpty() ? caminho.isEmpty() : caminho.equals(rota) || caminho.startsWith(rota + "/");
    }
}
