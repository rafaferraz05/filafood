package br.edu.cesar.filafood.apresentacao.layout;

import java.util.Arrays;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.RouterLink;

import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;

/** Faixa do protótipo, com o menu do perfil que usa a tela atual. */
public class Topbar extends Div {

    private final Div navegacao = new Div();
    private final Span perfil = new Span();
    private final Span unidade = new Span("Unidade: " + UnidadeDeDemonstracao.NOME);

    public Topbar() {
        addClassName("topbar");

        Div selo = new Div();
        selo.addClassName("marca-selo");
        selo.setText("FF");

        Div nome = new Div();
        nome.addClassName("marca-nome");
        nome.setText("FilaFood");

        Div sub = new Div();
        sub.addClassName("marca-sub");
        sub.setText("rede de restaurantes");

        Div textos = new Div();
        textos.add(nome, sub);

        Div marca = new Div();
        marca.addClassName("marca");
        marca.add(selo, textos);

        unidade.addClassNames("pill", "pill-clara");

        perfil.addClassNames("pill", "pill-amarela");
        navegacao.addClassName("topbar-nav");
        navegacao.getElement().setAttribute("role", "navigation");
        navegacao.getElement().setAttribute("aria-label", "Telas do perfil");

        Div pills = new Div();
        pills.addClassName("topbar-pills");
        pills.add(unidade, perfil);

        add(marca, navegacao, pills);
    }

    public void marcarAtual(String caminho, String perfilSolicitado) {
        navegacao.removeAll();
        var telaAtual = Arrays.stream(TelaDoMenu.values()).filter(tela -> tela.correspondeA(caminho)).findFirst();
        var perfilAtual = telaAtual.flatMap(tela -> tela.perfilPara(perfilSolicitado));
        perfil.setText(perfilAtual.map(PerfilDeNavegacao::titulo).orElse("Demonstração"));
        unidade.setVisible(perfilAtual.filter(papel ->
                papel == PerfilDeNavegacao.GESTOR && !TelaDoMenu.FUNCIONARIOS.correspondeA(caminho)).isPresent());
        navegacao.setVisible(perfilAtual.isPresent());
        perfilAtual.ifPresent(papel -> mostrarLinks(papel, caminho));
    }

    private void mostrarLinks(PerfilDeNavegacao papel, String caminho) {
        for (TelaDoMenu tela : TelaDoMenu.values()) {
            if (!tela.aparecePara(papel)) {
                continue;
            }
            RouterLink link = tela.linkPara(papel);
            link.addClassName("topbar-nav-item");
            if (tela.correspondeA(caminho)) {
                link.addClassName("topbar-nav-atual");
                link.getElement().setAttribute("aria-current", "page");
            }
            navegacao.add(link);
        }
    }
}
