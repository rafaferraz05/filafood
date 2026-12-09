package br.edu.cesar.filafood.apresentacao.compras;

import static br.edu.cesar.filafood.apresentacao.compras.FornecedoresRota.moeda;
import static br.edu.cesar.filafood.apresentacao.compras.FornecedoresRota.numero;
import static br.edu.cesar.filafood.apresentacao.compras.FornecedoresRota.quantidade;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

import br.edu.cesar.filafood.aplicacao.compras.AlterarOrdemDeCompra;
import br.edu.cesar.filafood.aplicacao.compras.CriarOrdemDeCompra;
import br.edu.cesar.filafood.aplicacao.compras.FornecedorDetalhe;
import br.edu.cesar.filafood.aplicacao.compras.ItemDoCatalogoResumo;
import br.edu.cesar.filafood.aplicacao.compras.ItemParaOrdem;
import br.edu.cesar.filafood.aplicacao.compras.ListarFornecedores;
import br.edu.cesar.filafood.aplicacao.compras.ListarOrdensDeCompra;
import br.edu.cesar.filafood.aplicacao.compras.NovaOrdemDeCompra;
import br.edu.cesar.filafood.aplicacao.compras.OrdemDeCompraDetalhe;
import br.edu.cesar.filafood.aplicacao.compras.ReceberItemDaOrdem;
import br.edu.cesar.filafood.aplicacao.compras.RecebimentoDeItem;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;

/**
 * Tela de Ordens de compra (F7 RN 5 e RN 6): cria a ordem em rascunho com o preço do catálogo, envia,
 * cancela e registra o recebimento por item, que gera a entrada por compra no estoque (F1 RN 3).
 */
@Route(value = "ordens-de-compra", layout = MainLayout.class)
@PageTitle("FilaFood · Ordens de compra")
public class OrdensDeCompraRota extends Div implements BeforeEnterObserver {

    static final String PARAMETRO_ORDEM = "ordem";

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("America/Recife"));
    private static final String RODAPE = "O preço unitário de cada item é copiado do catálogo quando a ordem é criada "
            + "e não muda depois. A ordem só é alterada em rascunho; o cancelamento vale em rascunho ou na ordem "
            + "enviada sem recebimento. Cada recebimento gera uma entrada por compra no estoque, com o custo "
            + "gravado na ordem, e as ordens enviadas ou recebidas parcialmente contam como abertas na sugestão.";

    private final ListarOrdensDeCompra listar;
    private final ListarFornecedores fornecedores;
    private final CriarOrdemDeCompra criar;
    private final AlterarOrdemDeCompra alterar;
    private final ReceberItemDaOrdem receber;

    private final Cabecalho cabecalho = new Cabecalho("Ordens de compra",
            "Ordens da unidade " + UnidadeDeDemonstracao.NOME + " aos fornecedores, do rascunho ao recebimento.");
    private final Paragraph aviso = new Paragraph();
    private final Div conteudo = new Div();

    private List<OrdemDeCompraDetalhe> ordens = List.of();
    private List<FornecedorDetalhe> ativos = List.of();
    private String ordemSelecionadaId;

    public OrdensDeCompraRota(ListarOrdensDeCompra listar, ListarFornecedores fornecedores,
            CriarOrdemDeCompra criar, AlterarOrdemDeCompra alterar, ReceberItemDaOrdem receber) {
        this.listar = listar;
        this.fornecedores = fornecedores;
        this.criar = criar;
        this.alterar = alterar;
        this.receber = receber;

        aviso.setVisible(false);
        RouterLink sugestoes = new RouterLink("Ver sugestões de compra", SugestoesDeCompraRota.class);
        sugestoes.addClassNames("btn", "btn-claro");
        Div barra = new Div();
        barra.addClassName("barra");
        barra.add(sugestoes);

        Paragraph rodape = new Paragraph(RODAPE);
        rodape.addClassName("rodape");
        add(cabecalho, aviso, barra, conteudo, rodape);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent evento) {
        evento.getLocation().getQueryParameters().getSingleParameter(PARAMETRO_ORDEM)
                .ifPresent(id -> ordemSelecionadaId = id);
        carregar();
    }

    private void carregar() {
        ordens = listar.executar(UnidadeDeDemonstracao.ID);
        ativos = fornecedores.executar(UnidadeDeDemonstracao.ID).stream()
                .filter(FornecedorDetalhe::ativo)
                .filter(f -> f.itens().stream().anyMatch(ItemDoCatalogoResumo::insumoAtivo))
                .toList();
        if (ordemSelecionadaId == null || ordens.stream().noneMatch(o -> o.id().equals(ordemSelecionadaId))) {
            ordemSelecionadaId = ordens.isEmpty() ? null : ordens.get(0).id();
        }
        render();
    }

    private void render() {
        long abertas = ordens.stream().filter(OrdemDeCompraDetalhe::podeReceber).count();
        long rascunhos = ordens.stream().filter(OrdemDeCompraDetalhe::podeSerAlterada).count();
        cabecalho.badges(Badge.neutro(ordens.size() + " ordens"),
                abertas == 0 ? Badge.ok("nenhuma aberta") : Badge.alerta(abertas + " aguardando recebimento"),
                Badge.neutro(rascunhos + " em rascunho"));

        conteudo.removeAll();
        conteudo.add(cardNovaOrdem(), cardOrdens());
        ordens.stream().filter(o -> o.id().equals(ordemSelecionadaId)).findFirst()
                .ifPresent(ordem -> conteudo.add(cardOrdem(ordem), cardHistorico(ordem)));
    }

    // ----- RN 5: criação ----------------------------------------------------------------------

    private Div cardNovaOrdem() {
        Div card = card("Nova ordem de compra (F7 RN 5)", "o preço vem do catálogo do fornecedor");
        Div corpo = new Div();
        corpo.addClassName("card-corpo");
        if (ativos.isEmpty()) {
            corpo.add(new Paragraph("Nenhum fornecedor ativo tem insumo ativo no catálogo. Cadastre o catálogo na "
                    + "tela de Fornecedores."));
            card.add(corpo);
            return card;
        }

        Select<FornecedorDetalhe> fornecedor = new Select<>();
        fornecedor.setItems(ativos);
        fornecedor.setItemLabelGenerator(FornecedorDetalhe::nome);
        fornecedor.setWidthFull();
        Select<ItemDoCatalogoResumo> insumo = new Select<>();
        insumo.setItemLabelGenerator(OrdensDeCompraRota::rotuloDoCatalogo);
        insumo.setWidthFull();
        Input qtd = Entradas.texto();
        qtd.setPlaceholder("Ex.: 40");

        fornecedor.addValueChangeListener(evento -> opcoesDoCatalogo(insumo, evento.getValue(), Set.of()));
        fornecedor.setValue(ativos.get(0));

        Div campos = new Div();
        campos.addClassName("linha-campos");
        campos.add(new Campo("Fornecedor", fornecedor), new Campo("Insumo do catálogo", insumo),
                new Campo("Quantidade", qtd));

        Div acoes = new Div();
        acoes.addClassName("acoes-form");
        acoes.add(Acao.primario("Criar ordem em rascunho", () -> executar(() -> {
            ItemDoCatalogoResumo item = insumo.getValue();
            ordemSelecionadaId = criar.executar(new NovaOrdemDeCompra(UnidadeDeDemonstracao.ID,
                    fornecedor.getValue() == null ? null : fornecedor.getValue().id(),
                    List.of(new ItemParaOrdem(item == null ? null : item.insumoId(),
                            numero(qtd.getValue(), "a quantidade")))));
            return "Ordem criada em rascunho para " + fornecedor.getValue().nome() + ".";
        })));
        corpo.add(campos, acoes);
        card.add(corpo);
        return card;
    }

    private static void opcoesDoCatalogo(Select<ItemDoCatalogoResumo> insumo, FornecedorDetalhe fornecedor,
            Set<String> jaNaOrdem) {
        List<ItemDoCatalogoResumo> opcoes = fornecedor == null ? List.of() : fornecedor.itens().stream()
                .filter(ItemDoCatalogoResumo::insumoAtivo)
                .filter(item -> !jaNaOrdem.contains(item.insumoId()))
                .toList();
        insumo.setItems(opcoes);
        insumo.setValue(opcoes.isEmpty() ? null : opcoes.get(0));
    }

    private static String rotuloDoCatalogo(ItemDoCatalogoResumo item) {
        return item.insumoNome() + " · " + moeda(item.precoUnitario()) + "/" + item.unidadeDeMedida() + " · mín. "
                + quantidade(item.quantidadeMinima()) + " " + item.unidadeDeMedida();
    }

    // ----- Lista ------------------------------------------------------------------------------

    private Div cardOrdens() {
        Div card = card("Ordens da unidade", "mais recentes primeiro");
        if (ordens.isEmpty()) {
            Paragraph vazio = new Paragraph("Nenhuma ordem de compra. Crie a primeira acima ou a partir de uma "
                    + "sugestão de compra.");
            vazio.addClassName("vazio");
            card.add(vazio);
            return card;
        }
        Tabela tabela = new Tabela("Ordem", "Fornecedor", "Criada em", "Itens", "Valor", "Estado");
        for (OrdemDeCompraDetalhe ordem : ordens) {
            tabela.linha(
                    celulaOrdem(ordem),
                    new Span(ordem.fornecedorNome()),
                    new Span(dataHora(ordem.criadaEm())),
                    new Span(String.valueOf(ordem.itens().size())),
                    new Span(moeda(ordem.valorTotal())),
                    badgeDoEstado(ordem.estado()));
        }
        card.add(tabela);
        return card;
    }

    private Component celulaOrdem(OrdemDeCompraDetalhe ordem) {
        if (ordem.id().equals(ordemSelecionadaId)) {
            Span selecionada = new Span(codigo(ordem));
            selecionada.addClassName("destaque");
            return selecionada;
        }
        return Acao.link(codigo(ordem), () -> {
            ordemSelecionadaId = ordem.id();
            aviso.setVisible(false);
            render();
        });
    }

    // ----- Ordem selecionada: RN 5 (rascunho, envio, cancelamento) e RN 6 (recebimento) --------

    private Div cardOrdem(OrdemDeCompraDetalhe ordem) {
        Div card = card("Ordem " + codigo(ordem) + " · " + ordem.fornecedorNome(), ordem.estado());
        Tabela tabela = new Tabela("Insumo", "Quantidade", "Preço unitário", "Valor", "Recebido", "Pendente",
                ordem.podeSerAlterada() ? "Alterar quantidade" : ordem.podeReceber() ? "Receber (F7 RN 6)" : "Situação");
        for (OrdemDeCompraDetalhe.Item item : ordem.itens()) {
            tabela.linha(
                    celulaInsumo(item),
                    new Span(quantidade(item.quantidade()) + " " + item.unidadeDeMedida()),
                    new Span(moeda(item.precoUnitario())),
                    new Span(moeda(item.valor())),
                    new Span(quantidade(item.recebida()) + " " + item.unidadeDeMedida()),
                    new Span(quantidade(item.pendente()) + " " + item.unidadeDeMedida()),
                    acaoDoItem(ordem, item));
        }
        card.add(tabela);

        Div corpo = new Div();
        corpo.addClassName("card-corpo");
        corpo.add(new Paragraph("Valor total: " + moeda(ordem.valorTotal()) + "."));
        if (ordem.podeSerAlterada()) {
            corpo.add(formIncluirItem(ordem));
        }
        Div acoes = new Div();
        acoes.addClassName("acoes-form");
        if (ordem.podeSerAlterada()) {
            acoes.add(Acao.primario("Enviar ao fornecedor", () -> executar(() -> {
                alterar.enviar(ordem.id());
                return "Ordem " + codigo(ordem) + " enviada a " + ordem.fornecedorNome() + ".";
            })));
        }
        if (ordem.podeSerCancelada()) {
            acoes.add(Acao.perigo("Cancelar ordem", () -> executar(() -> {
                alterar.cancelar(ordem.id());
                return "Ordem " + codigo(ordem) + " cancelada.";
            })));
        }
        if (acoes.getChildren().findAny().isPresent()) {
            corpo.add(acoes);
        }
        card.add(corpo);
        return card;
    }

    private static Component celulaInsumo(OrdemDeCompraDetalhe.Item item) {
        Span nome = new Span(item.insumoNome());
        nome.addClassName("destaque");
        return nome;
    }

    private Component acaoDoItem(OrdemDeCompraDetalhe ordem, OrdemDeCompraDetalhe.Item item) {
        if (ordem.podeSerAlterada()) {
            Input nova = Entradas.texto();
            nova.setValue(quantidade(item.quantidade()));
            Div celula = new Div();
            celula.addClassName("acoes-form");
            celula.add(nova,
                    Acao.link("Alterar", () -> executar(() -> {
                        alterar.alterarQuantidade(ordem.id(), item.itemId(), numero(nova.getValue(), "a quantidade"));
                        return "Quantidade de " + item.insumoNome() + " alterada.";
                    })),
                    Acao.link("Remover", () -> executar(() -> {
                        alterar.removerItem(ordem.id(), item.itemId());
                        return item.insumoNome() + " removido da ordem.";
                    })));
            return celula;
        }
        if (ordem.podeReceber() && item.pendente().signum() > 0) {
            Input recebida = Entradas.texto();
            recebida.setValue(quantidade(item.pendente()));
            Div celula = new Div();
            celula.addClassName("acoes-form");
            celula.add(recebida, Acao.primario("Receber", () -> executar(() -> {
                var qtd = numero(recebida.getValue(), "a quantidade recebida");
                receber.executar(new RecebimentoDeItem(ordem.id(), item.itemId(), qtd));
                return "Recebido " + quantidade(qtd) + " " + item.unidadeDeMedida() + " de " + item.insumoNome()
                        + ": entrada por compra registrada no estoque a " + moeda(item.precoUnitario()) + ".";
            })));
            return celula;
        }
        return item.pendente().signum() == 0 ? Badge.ok("completo") : Badge.neutro("—");
    }

    private Component formIncluirItem(OrdemDeCompraDetalhe ordem) {
        Set<String> jaNaOrdem = ordem.itens().stream().map(OrdemDeCompraDetalhe.Item::insumoId)
                .collect(Collectors.toSet());
        FornecedorDetalhe fornecedor = ativos.stream().filter(f -> f.id().equals(ordem.fornecedorId()))
                .findFirst().orElse(null);
        Select<ItemDoCatalogoResumo> insumo = new Select<>();
        insumo.setItemLabelGenerator(OrdensDeCompraRota::rotuloDoCatalogo);
        insumo.setWidthFull();
        opcoesDoCatalogo(insumo, fornecedor, jaNaOrdem);
        if (insumo.getValue() == null) {
            return new Paragraph("Todos os insumos ativos do catálogo de " + ordem.fornecedorNome()
                    + " já estão na ordem.");
        }
        Input qtd = Entradas.texto();
        qtd.setPlaceholder("Quantidade");
        Div campos = new Div();
        campos.addClassName("linha-campos-2");
        campos.add(new Campo("Incluir insumo do catálogo", insumo), new Campo("Quantidade", qtd));
        Div acoes = new Div();
        acoes.addClassName("acoes-form");
        acoes.add(Acao.claro("Incluir na ordem", () -> executar(() -> {
            ItemDoCatalogoResumo item = insumo.getValue();
            alterar.incluirItem(ordem.id(), new ItemParaOrdem(item.insumoId(), numero(qtd.getValue(), "a quantidade")));
            return item.insumoNome() + " incluído na ordem.";
        })));
        Div bloco = new Div();
        bloco.add(campos, acoes);
        return bloco;
    }

    private Div cardHistorico(OrdemDeCompraDetalhe ordem) {
        Div card = card("Histórico da ordem " + codigo(ordem), "transições e recebimentos");
        Tabela transicoes = new Tabela("Estado", "Data e hora");
        ordem.transicoes().forEach(t -> transicoes.linha(badgeDoEstado(t.estado()), new Span(dataHora(t.em()))));
        card.add(transicoes);
        if (!ordem.recebimentos().isEmpty()) {
            Tabela recebimentos = new Tabela("Recebimento", "Quantidade", "Custo unitário", "Data e hora");
            ordem.recebimentos().forEach(r -> recebimentos.linha(
                    new Span(r.insumoNome()),
                    new Span(quantidade(r.quantidade()) + " " + r.unidadeDeMedida()),
                    new Span(moeda(r.custoUnitario())),
                    new Span(dataHora(r.em()))));
            card.add(recebimentos);
        }
        return card;
    }

    // ----- Apoio ------------------------------------------------------------------------------

    /** Executa a ação, recarrega e mostra a mensagem de sucesso ou a recusa da regra. */
    private void executar(java.util.function.Supplier<String> acao) {
        try {
            String mensagem = acao.get();
            carregar();
            mostrarAviso(mensagem, true);
        } catch (IllegalArgumentException excecao) {
            mostrarAviso(excecao.getMessage(), false);
        }
    }

    static Component badgeDoEstado(String estado) {
        return switch (estado) {
            case "recebida" -> Badge.ok(estado);
            case "enviada" -> Badge.alerta(estado);
            case "recebida parcialmente" -> Badge.repor(estado);
            default -> Badge.neutro(estado);
        };
    }

    private static String codigo(OrdemDeCompraDetalhe ordem) {
        return "#" + ordem.id().substring(0, 8);
    }

    private static String dataHora(Instant instante) {
        return instante == null ? "—" : DATA_HORA.format(instante);
    }

    private static Div card(String titulo, String direita) {
        Div card = new Div();
        card.addClassName("card");
        Div cabecalhoDoCard = new Div();
        cabecalhoDoCard.addClassName("card-titulo");
        cabecalhoDoCard.add(new Span(titulo));
        Span dir = new Span(direita);
        dir.addClassName("dir");
        cabecalhoDoCard.add(dir);
        card.add(cabecalhoDoCard);
        return card;
    }

    private void mostrarAviso(String texto, boolean sucesso) {
        aviso.setText(texto);
        aviso.removeClassNames("aviso-ok", "aviso-erro");
        aviso.addClassName(sucesso ? "aviso-ok" : "aviso-erro");
        aviso.setVisible(true);
    }
}
