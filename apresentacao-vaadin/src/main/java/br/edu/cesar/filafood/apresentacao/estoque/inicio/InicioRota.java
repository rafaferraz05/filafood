package br.edu.cesar.filafood.apresentacao.estoque.inicio;

import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.ADMINISTRADOR;
import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.CLIENTE;
import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.COZINHA;
import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.ENTREGADOR;
import static br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao.GESTOR;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.PerfilDeNavegacao;
import br.edu.cesar.filafood.apresentacao.layout.TelaDoMenu;

@Route(value = "", layout = MainLayout.class)
@PageTitle("FilaFood")
public class InicioRota extends Div {

    public InicioRota() {
        Cabecalho cabecalho = new Cabecalho("Escolha seu perfil",
                "Cada perfil abre as telas que você vai usar na demonstração.");

        Div grid = new Div();
        grid.addClassName("perfis-iniciais");
        grid.add(card(CLIENTE, "Monte seu pedido, acompanhe o andamento e consulte seus pontos.",
                        "Fazer um pedido", TelaDoMenu.MEU_PEDIDO),
                card(GESTOR, "Gerencie a equipe, o estoque, as compras e o despacho da unidade.",
                        "Abrir gestão da unidade", TelaDoMenu.INSUMOS),
                card(COZINHA, "Consulte a fila e inicie ou conclua o preparo dos pedidos.",
                        "Abrir fila de preparo", TelaDoMenu.PREPARO),
                card(ENTREGADOR, "Consulte suas entregas e registre retirada, entrega ou falha.",
                        "Abrir minhas entregas", TelaDoMenu.MINHAS_ENTREGAS),
                card(ADMINISTRADOR, "Gerencie as unidades e o cadastro de produtos do cardápio.",
                        "Abrir administração da rede", TelaDoMenu.UNIDADES));

        add(cabecalho, grid);
    }

    private Div card(PerfilDeNavegacao perfil, String descricao, String acao, TelaDoMenu destino) {
        H2 titulo = new H2(perfil.titulo());
        titulo.addClassName("card-titulo");
        RouterLink link = new RouterLink(acao, destino.view());
        link.addClassNames("btn", "btn-primario");
        Div corpo = new Div();
        corpo.addClassName("card-corpo");
        corpo.add(new Paragraph(descricao), link);

        Div card = new Div();
        card.addClassName("card");
        card.add(titulo, corpo);
        return card;
    }
}
