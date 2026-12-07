package br.edu.cesar.filafood.apresentacao.atendimento.pedido;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.atendimento.pedido.CatalogoParaPedido;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.PedidoClienteServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.ProdutoParaPedido;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.RegiaoDeEntregaServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.atendimento.ItemDoPedido;
import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;

@Route(value = "meu-pedido", layout = MainLayout.class)
@PageTitle("FilaFood · Meu pedido")
public class MeuPedidoRota extends Div {

    private final SessaoDoCliente cliente;
    private final PedidoClienteServicoAplicacao servico;
    private final RegiaoDeEntregaServicoAplicacao localizador;
    private final Pedido rascunho;
    private final List<String> regioes;
    private final Input nome;
    private final Input endereco;
    private final Input regiao;
    private final Input cep = entrada("CEP", "");
    private final Paragraph erroEnvio = erro();
    private final Paragraph erroCep = erro();
    private final Paragraph retornoDaRegiao = new Paragraph();
    private final Div itens = new Div();
    private final Select<CatalogoParaPedido> unidade = new Select<>();
    private final Paragraph regraDaUnidade = new Paragraph();
    private final Select<ProdutoParaPedido> produto = new Select<>();
    private final Input quantidadeParaAdicionar = entrada("Quantidade para adicionar", "1");
    private final Paragraph erroAdicao = erro();
    private final Paragraph disponibilidadeDoCatalogo = new Paragraph();
    private final NativeButton adicionar = Acao.primario("Adicionar", this::adicionarItem);
    private String regiaoDoCep = "";

    public MeuPedidoRota(SessaoDoCliente cliente, PedidoClienteServicoAplicacao servico,
            RegiaoDeEntregaServicoAplicacao localizador) {
        this.cliente = cliente;
        this.servico = servico;
        this.localizador = localizador;
        rascunho = cliente.rascunho();
        regioes = localizador.regioesCadastradas();
        nome = entrada("Nome do cliente", rascunho.nomeCliente());
        endereco = entrada("Endereço de entrega", rascunho.endereco());
        endereco.setPlaceholder("Rua, número, bairro");
        regiao = entrada("Região de entrega", rascunho.regiao());
        regiao.setPlaceholder("Preenchida pelo endereço ou CEP");
        cep.setPlaceholder("00000-000");
        cep.getElement().setAttribute("inputmode", "numeric");
        retornoDaRegiao.addClassName("vazio-nota");
        retornoDaRegiao.getElement().setAttribute("role", "status");
        retornoDaRegiao.setVisible(false);

        for (Input campo : List.of(nome, endereco, regiao)) {
            campo.setValueChangeMode(ValueChangeMode.EAGER);
            campo.addValueChangeListener(evento -> {
                if (cliente.atual(rascunho)) {
                    if (campo == endereco) {
                        preencherRegiao();
                    } else if (campo == regiao && evento.isFromClient()) {
                        retornoDaRegiao.setVisible(false);
                    }
                    atualizarDados();
                    erroEnvio.setVisible(false);
                }
            });
        }
        cep.addValueChangeListener(evento -> {
            erroCep.setVisible(false);
            if (cliente.atual(rascunho) && !regiaoDoCep.isEmpty()) {
                regiaoDoCep = "";
                preencherRegiao();
                atualizarDados();
            }
        });
        regiao.addValueChangeListener(evento -> {
            if (cliente.atual(rascunho)) {
                atualizarCatalogo(false);
            }
        });

        Div grade = new Div(ExibicaoDoPedido.cartao("Dados da entrega", new Campo("Nome do cliente", nome),
                new Campo("Endereço de entrega", endereco), new Campo("CEP (opcional)", cep),
                Acao.claro("Consultar CEP", this::consultarCep), erroCep,
                new Campo("Região de entrega", regiao), retornoDaRegiao, erroEnvio),
                ExibicaoDoPedido.cartao("Itens do pedido", itens));
        grade.addClassName("grid-2");

        Div acoes = new Div(Acao.primario("Enviar pedido", this::enviar),
                Acao.perigo("Descartar rascunho", this::confirmarDescarte), ExibicaoDoPedido.historico());
        acoes.addClassName("acoes-form");
        add(new Cabecalho("Meu pedido", "Monte seu rascunho e confira os dados antes de enviar."),
                grade, adicao(), acoes);
        renderizarItens();
    }

    private void consultarCep() {
        tentar(erroCep, () -> {
            regiaoDoCep = localizador.peloCep(cep.getValue(), regioes)
                    .orElseThrow(() -> new RegraDeNegocioException(
                            "não foi possível identificar a região pelo CEP. Confira o CEP ou informe o bairro"));
            preencherRegiao();
            atualizarDados();
        });
    }

    private void preencherRegiao() {
        String regiaoDoEndereco = localizador.peloEndereco(endereco.getValue(), regioes).orElse("");
        if (!regiaoDoEndereco.isEmpty() && !regiaoDoCep.isEmpty() && !regiaoDoEndereco.equalsIgnoreCase(regiaoDoCep)) {
            regiao.clear();
            informarRegiao("O endereço e o CEP indicam bairros diferentes. Confira os dados e confirme a região.");
        } else if (!regiaoDoEndereco.isEmpty()) {
            regiao.setValue(regiaoDoEndereco);
            informarRegiao("Região preenchida pelo endereço. Confira antes de enviar.");
        } else if (!regiaoDoCep.isEmpty()) {
            regiao.setValue(regiaoDoCep);
            informarRegiao("Região preenchida pelo CEP. Confira antes de enviar.");
        } else {
            regiao.clear();
            retornoDaRegiao.setVisible(false);
        }
    }

    private void informarRegiao(String mensagem) {
        retornoDaRegiao.setText(mensagem);
        retornoDaRegiao.setVisible(true);
    }

    private Section adicao() {
        unidade.setId("unidade-do-pedido");
        unidade.setAriaLabel("Unidade do pedido");
        unidade.setPlaceholder("Selecione uma unidade");
        unidade.setItemLabelGenerator(CatalogoParaPedido::nomeDaUnidade);
        unidade.addValueChangeListener(evento -> {
            if (evento.isFromClient()) {
                atualizarProdutos();
            }
        });
        regraDaUnidade.addClassName("vazio-nota");
        produto.setId("produto-do-pedido");
        produto.setAriaLabel("Produto");
        produto.setPlaceholder("Selecione um produto");
        produto.setItemLabelGenerator(item -> item.nome() + " · " + item.unidade());
        quantidadeParaAdicionar.getElement().setAttribute("inputmode", "numeric");
        disponibilidadeDoCatalogo.addClassName("vazio-nota");
        disponibilidadeDoCatalogo.getElement().setAttribute("role", "status");
        Div campos = new Div(new Campo("Produto", produto), new Campo("Quantidade", quantidadeParaAdicionar));
        campos.addClassName("linha-campos-2");
        return ExibicaoDoPedido.cartao("Adicionar ao pedido", new Campo("Unidade do pedido", unidade),
                regraDaUnidade, campos, disponibilidadeDoCatalogo, erroAdicao, adicionar);
    }

    private void adicionarItem() {
        tentar(erroAdicao, () -> {
            if (produto.getValue() == null) {
                throw new RegraDeNegocioException("informe o produto");
            }
            atualizarDados();
            servico.adicionar(rascunho, produto.getValue().id(), quantidade(quantidadeParaAdicionar));
            renderizarItens();
        });
    }

    private void atualizarCatalogo(boolean manterUnidade) {
        CatalogoParaPedido anterior = unidade.getValue();
        boolean temItens = !rascunho.itens().isEmpty();
        List<CatalogoParaPedido> catalogos = servico.catalogos(regiao.getValue(), rascunho.itens());
        unidade.setItems(catalogos);
        catalogos.stream()
                .filter(catalogo -> manterUnidade && anterior != null && catalogo.unidadeId().equals(anterior.unidadeId()))
                .findFirst().or(() -> catalogos.stream().findFirst()).ifPresentOrElse(unidade::setValue, unidade::clear);
        unidade.setEnabled(!temItens && catalogos.size() > 1);
        regraDaUnidade.setText(temItens
                ? "Para trocar de unidade, remova todos os itens do rascunho."
                : "Escolha apenas uma unidade para concluir seu pedido.");
        atualizarProdutos();
    }

    private void atualizarProdutos() {
        ProdutoParaPedido selecionado = produto.getValue();
        CatalogoParaPedido selecionada = unidade.getValue();
        List<ProdutoParaPedido> opcoes = selecionada == null ? List.of() : selecionada.produtos();
        produto.setItems(opcoes);
        if (selecionado != null && opcoes.contains(selecionado)) {
            produto.setValue(selecionado);
        }
        produto.setEnabled(!opcoes.isEmpty());
        adicionar.setEnabled(!opcoes.isEmpty());
        disponibilidadeDoCatalogo.setVisible(opcoes.isEmpty());
        disponibilidadeDoCatalogo.setText(regiao.getValue().isBlank()
                ? "Informe a região de entrega para ver os produtos."
                : "Nenhum produto disponível para esta região e composição.");
        erroAdicao.setVisible(false);
    }

    private void renderizarItens() {
        erroEnvio.setVisible(false);
        atualizarCatalogo(true);
        itens.removeAll();
        if (rascunho.itens().isEmpty()) {
            itens.add(new Paragraph("Nenhum item adicionado."));
            return;
        }
        Paragraph recusa = erro();
        Tabela tabela = new Tabela("Produto", "Quantidade", "Ações");
        tabela.addClassName("tabela-rolavel");
        Map<String, String> nomesDosItens = servico.nomesDosItens(rascunho.itens());
        for (ItemDoPedido item : rascunho.itens()) {
            String produto = nomesDosItens.getOrDefault(item.produto(), "Produto fora do cardápio");
            Div acoes = new Div(Acao.link("Editar", () -> editarItem(item, produto)),
                    Acao.claro("Remover", () -> tentar(recusa, () -> {
                        rascunho.remover(item.produto());
                        renderizarItens();
                    })));
            acoes.addClassName("acoes");
            tabela.linha(new Span(produto), new Span(String.valueOf(item.quantidade())), acoes);
        }
        itens.add(tabela, recusa);
    }

    private void editarItem(ItemDoPedido item, String produto) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Editar item");
        Input qtd = entrada("Nova quantidade", String.valueOf(item.quantidade()));
        qtd.getElement().setAttribute("inputmode", "numeric");
        Paragraph recusa = erro();
        dialog.add(new Paragraph(produto), new Campo("Quantidade", qtd), recusa);
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.primario("Salvar", () -> tentar(recusa, () -> {
            rascunho.alterarQuantidade(item.produto(), quantidade(qtd));
            dialog.close();
            renderizarItens();
        })));
        dialog.open();
    }

    private void confirmarDescarte() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Descartar rascunho");
        Paragraph recusa = erro();
        dialog.add(new Paragraph("Os dados e os itens deste rascunho serão descartados."), recusa);
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Confirmar descarte", () ->
                tentar(recusa, () -> {
                    cliente.encerrar(rascunho);
                    getUI().orElseThrow().getPage().reload();
                })));
        dialog.open();
    }

    private void enviar() {
        tentar(erroEnvio, () -> {
            atualizarDados();
            UUID pedido = servico.enviar(cliente.id(), rascunho);
            cliente.encerrar(rascunho);
            getUI().orElseThrow().navigate(DetalhePedidoRota.class, pedido.toString());
        });
    }

    private void atualizarDados() {
        rascunho.editarDados(nome.getValue(), endereco.getValue(), regiao.getValue());
    }

    private void tentar(Paragraph recusa, Runnable operacao) {
        recusa.setVisible(false);
        try {
            cliente.exigirAtual(rascunho);
            operacao.run();
        } catch (RegraDeNegocioException erro) {
            recusa.setText(erro.getMessage());
            recusa.setVisible(true);
        }
    }

    private static int quantidade(Input campo) {
        try {
            return Integer.parseInt(campo.getValue().strip());
        } catch (NumberFormatException erro) {
            throw new RegraDeNegocioException("informe uma quantidade inteira maior que zero");
        }
    }

    private static Input entrada(String rotulo, String valor) {
        Input campo = Entradas.texto();
        campo.setAriaLabel(rotulo);
        campo.setValue(valor);
        return campo;
    }

    private static Paragraph erro() {
        Paragraph aviso = new Paragraph();
        aviso.addClassName("aviso-erro");
        aviso.getElement().setAttribute("role", "alert");
        aviso.setVisible(false);
        return aviso;
    }
}
