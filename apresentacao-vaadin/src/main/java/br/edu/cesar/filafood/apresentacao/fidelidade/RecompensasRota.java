package br.edu.cesar.filafood.apresentacao.fidelidade;

import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.layout.*;
import br.edu.cesar.filafood.aplicacao.cardapio.*;
import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao.AcaoDoCatalogo;
import br.edu.cesar.filafood.dominio.fidelidade.*;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.router.*;
import org.springframework.core.env.Environment;

@Route(value = "recompensas", layout = MainLayout.class)
@PageTitle("FilaFood — Recompensas")
public class RecompensasRota extends Div {
    private final FidelidadeServicoAplicacao servico;
    private final ListarCardapioDaUnidade cardapio;
    private final Environment ambiente;
    private final Div conteudo = new Div();
    private final Paragraph aviso = new Paragraph();
    public RecompensasRota(FidelidadeServicoAplicacao servico, ListarCardapioDaUnidade cardapio, Environment ambiente) {
        this.servico = servico; this.cardapio = cardapio; this.ambiente = ambiente;
        add(new Cabecalho("Recompensas", "Administração do catálogo de fidelidade."));
        if (!DemonstracaoDaFidelidade.habilitada(ambiente)) {
            add(new Paragraph("Esta tela está disponível apenas na demonstração local (perfil dev).")); return;
        }
        add(new Paragraph("Perfil de demonstração: gestor da unidade " + UnidadeDeDemonstracao.NOME), aviso,
                Acao.primario("Nova recompensa", () -> editar(null)), Acao.claro("Atualizar", this::recarregar), conteudo);
        recarregar();
    }
    private void recarregar() {
        DemonstracaoDaFidelidade.exigir(ambiente);
        conteudo.removeAll();
        var recompensas = servico.catalogoAdministrativo();
        if (recompensas.isEmpty()) { conteudo.add(new Paragraph("Nenhuma recompensa cadastrada. Use Nova recompensa.")); return; }
        var tabela = new Tabela("Nome", "Quantidade", "Custo", "Estado", "Ações");
        for (var r : recompensas) {
            var o = r.oferta();
            var acoes = new Div();
            acoes.add(Acao.link("Editar", () -> editar(r)));
            boolean ativa = r.estado() == Recompensa.Estado.ATIVA;
            acoes.add(Acao.link(ativa ? "Desativar" : "Reativar", () -> alterar(r, ativa ? AcaoDoCatalogo.DESATIVAR : AcaoDoCatalogo.REATIVAR)));
            acoes.add(Acao.perigo("Excluir", () -> alterar(r, AcaoDoCatalogo.EXCLUIR)));
            tabela.linha(new Span(o.nome()), new Span(String.valueOf(o.quantidade())),
                    new Span(o.custoEmPontos() + " pontos"), new Span(r.estado().name()), acoes);
        }
        conteudo.add(tabela);
    }
    private void editar(EstadoPersistidoDaRecompensa anterior) {
        Dialog dialogo = new Dialog();
        dialogo.setHeaderTitle(anterior == null ? "Nova recompensa" : "Editar recompensa");
        TextField nome = new TextField("Nome"); nome.setMaxLength(255);
        TextField quantidade = new TextField("Quantidade"); quantidade.setValue("1");
        TextField pontos = new TextField("Custo em pontos");
        ComboBox<ProdutoCardapioDetalhe> produto = new ComboBox<>("Produto ativo");
        produto.setItemLabelGenerator(ProdutoCardapioDetalhe::nome);
        var produtos = cardapio.executar(UnidadeDeDemonstracao.ID).stream().filter(ProdutoCardapioDetalhe::ativo).toList();
        produto.setItems(produtos);
        if (anterior != null) {
            var o = anterior.oferta(); nome.setValue(o.nome()); quantidade.setValue(String.valueOf(o.quantidade()));
            pontos.setValue(String.valueOf(o.custoEmPontos()));
            produtos.stream().filter(p -> p.id().equals(o.produtoId())).findFirst().ifPresent(produto::setValue);
        }
        Paragraph erro = new Paragraph(produtos.isEmpty() ? "Cadastre ou ative um produto no Cardápio primeiro." : "");
        boolean[] concluida = { false };
        dialogo.add(nome, produto, quantidade, pontos, erro, Acao.primario("Salvar", () -> {
            if (concluida[0]) return;
            try {
                DemonstracaoDaFidelidade.exigir(ambiente);
                if (produto.getValue() == null) throw new RegraDeNegocioException("Selecione um produto ativo.");
                String idProduto = produto.getValue().id(); exigirProdutoAtivo(idProduto);
                int qtd = Integer.parseInt(quantidade.getValue().strip());
                long custo = Long.parseLong(pontos.getValue().strip());
                if (anterior == null) servico.cadastrarRecompensa(nome.getValue(), idProduto, qtd, custo, true);
                else servico.editarRecompensa(anterior.oferta().recompensaId(), nome.getValue(), idProduto, qtd, custo, true);
                concluida[0] = true; dialogo.close(); aviso.setText("Recompensa salva."); recarregar();
            } catch (NumberFormatException e) { erro.setText("Informe quantidade e custo como números inteiros positivos."); }
              catch (RegraDeNegocioException e) { erro.setText(e.getMessage()); }
        }), Acao.claro("Voltar", dialogo::close));
        dialogo.open();
    }
    private void exigirProdutoAtivo(String produtoId) {
        boolean ativo = cardapio.executar(UnidadeDeDemonstracao.ID).stream()
                .anyMatch(p -> p.id().equals(produtoId) && p.ativo());
        if (!ativo) throw new RegraDeNegocioException("O produto não está ativo nesta unidade. Atualize a seleção.");
    }
    private void alterar(EstadoPersistidoDaRecompensa r, AcaoDoCatalogo acao) {
        Dialog dialogo = new Dialog(); Paragraph erro = new Paragraph();
        String pergunta = acao == AcaoDoCatalogo.EXCLUIR
                ? "Excluir esta recompensa do catálogo? Os resgates anteriores serão preservados."
                : "Confirmar alteração para " + (acao == AcaoDoCatalogo.DESATIVAR ? "inativa" : "ativa") + "?";
        boolean[] concluida = { false };
        dialogo.add(new Paragraph(pergunta), erro, Acao.primario("Confirmar", () -> {
            if (concluida[0]) return;
            try {
                DemonstracaoDaFidelidade.exigir(ambiente);
                if (acao == AcaoDoCatalogo.REATIVAR) exigirProdutoAtivo(r.oferta().produtoId());
                servico.alterarEstadoDaRecompensa(r.oferta().recompensaId(), acao);
                concluida[0] = true; dialogo.close(); aviso.setText("Catálogo atualizado."); recarregar();
            } catch (RegraDeNegocioException e) { erro.setText(e.getMessage()); }
        }), Acao.claro("Voltar", dialogo::close));
        dialogo.open();
    }
}
