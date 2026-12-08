package br.edu.cesar.filafood.apresentacao.atendimento.unidade;

import java.util.List;
import java.util.Locale;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeResumo;
import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Busca;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.apresentacao.layout.Telefones;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;

@Route(value = "unidades", layout = MainLayout.class)
@PageTitle("FilaFood · Unidades")
public class UnidadesRota extends Div {

    private final UnidadeServicoAplicacao servico;
    private final Busca busca = new Busca("Buscar por nome ou região");
    private final Div lista = new Div();
    private final Paragraph aviso = new Paragraph();
    private List<UnidadeResumo> unidades = List.of();

    public UnidadesRota(UnidadeServicoAplicacao servico) {
        this.servico = servico;
        busca.campo().setAriaLabel("Buscar por nome ou região");
        busca.campo().setValueChangeMode(ValueChangeMode.LAZY);
        busca.campo().addValueChangeListener(evento -> renderizarLista());
        aviso.getElement().setAttribute("role", "status");
        aviso.setVisible(false);

        Div barra = new Div(busca, Acao.primario("Nova unidade", () -> abrirFormulario(null)));
        barra.addClassName("barra");
        Paragraph rodape = new Paragraph("A pausa no recebimento afeta apenas novos pedidos.");
        rodape.addClassName("rodape");
        add(new Cabecalho("Unidades", "Gerencie os cadastros e o recebimento de pedidos da rede."),
                aviso, barra, lista, rodape);
        recarregar();
    }

    private void recarregar() {
        unidades = servico.listar();
        renderizarLista();
    }

    private void renderizarLista() {
        String termo = busca.campo().getValue().strip().toLowerCase(Locale.ROOT);
        List<UnidadeResumo> filtradas = unidades.stream()
                .filter(unidade -> unidade.nome().toLowerCase(Locale.ROOT).contains(termo)
                        || unidade.regiao().toLowerCase(Locale.ROOT).contains(termo)
                        || unidade.regioesAdicionais().stream()
                                .anyMatch(regiao -> regiao.toLowerCase(Locale.ROOT).contains(termo)))
                .toList();
        lista.removeAll();
        if (filtradas.isEmpty()) {
            Div vazio = new Div(new Span(termo.isEmpty() ? "Nenhuma unidade cadastrada." : "Nenhuma unidade encontrada."));
            vazio.addClassName("vazio");
            lista.add(vazio);
            return;
        }

        Tabela tabela = new Tabela("ID", "Unidade", "Região principal", "Regiões adicionais",
                "Telefone", "Cadastro", "Recebimento", "Ações");
        tabela.addClassName("tabela-rolavel");
        for (UnidadeResumo unidade : filtradas) {
            String id = unidade.id().toString();
            Span codigo = new Span(id.substring(id.length() - 8));
            codigo.getElement().setAttribute("title", id);
            tabela.linha(codigo, Acao.link(unidade.nome(), () -> abrirDetalhes(unidade)),
                    new Span(unidade.regiao()), new Span(coberturaAdicional(unidade)),
                    new Span(Telefones.formatado(unidade.telefone())),
                    cadastro(unidade), recebimento(unidade), acoes(unidade));
        }
        lista.add(tabela);
    }

    private Div acoes(UnidadeResumo unidade) {
        Div acoes = new Div(Acao.link("Editar", () -> abrirFormulario(servico.obter(unidade.id()))));
        acoes.addClassName("acoes");
        acoes.add(Acao.apagada("Excluir", () -> confirmarExclusao(unidade)));
        if (!unidade.ativa()) {
            acoes.add(Acao.link("Reativar", () -> executar(null, aviso,
                    () -> servico.reativar(unidade.id()), "Unidade reativada.")));
            return acoes;
        }

        acoes.add(Acao.apagada("Desativar", () -> confirmarDesativacao(unidade)));
        if (unidade.disponivel()) {
            acoes.add(Acao.link("Pausar", () -> abrirPausa(unidade)));
        } else {
            acoes.add(Acao.link("Retomar", () -> executar(null, aviso,
                    () -> servico.retomar(unidade.id()), "Recebimento retomado.")));
        }
        return acoes;
    }

    private void abrirDetalhes(UnidadeResumo linha) {
        UnidadeResumo unidade = servico.obter(linha.id());
        Dialog dialog = dialogo(unidade.nome());
        Div corpo = corpo();
        corpo.add(new Paragraph("ID: " + unidade.id()), new Paragraph("Região principal: " + unidade.regiao()),
                new Paragraph("Regiões adicionais: " + coberturaAdicional(unidade)),
                new Paragraph("Telefone: " + Telefones.formatado(unidade.telefone())),
                cadastro(unidade), recebimento(unidade));
        if (!unidade.motivoPausa().isEmpty()) {
            corpo.add(new Paragraph("Motivo de pausa: " + unidade.motivoPausa()));
        }
        dialog.add(corpo);
        dialog.getFooter().add(Acao.claro("Fechar", dialog::close));
        dialog.open();
    }

    private void abrirFormulario(UnidadeResumo unidade) {
        boolean editando = unidade != null;
        Dialog dialog = dialogo(editando ? "Editar unidade" : "Nova unidade");
        Input nome = entrada("Nome da unidade", editando ? unidade.nome() : "");
        Input regiao = entrada("Região de atendimento", editando ? unidade.regiao() : "");
        Input adicionais = entrada("Regiões adicionais", editando ? String.join(", ", unidade.regioesAdicionais()) : "");
        adicionais.setPlaceholder("Separe por vírgulas");
        Input telefone = entrada("Telefone", editando && !unidade.telefone().isEmpty()
                ? Telefones.formatado(unidade.telefone()) : "");
        telefone.setPlaceholder("(81) 99999-1234");
        Paragraph erro = erroDoDialogo();
        Div corpo = corpo();
        corpo.add(erro, new Campo("Nome da unidade", nome), new Campo("Região de atendimento", regiao),
                new Campo("Regiões adicionais (opcional)", adicionais),
                new Campo("Telefone (opcional)", telefone));
        dialog.add(corpo);
        dialog.getFooter().add(Acao.claro("Cancelar", dialog::close), Acao.primario("Salvar", () -> executar(dialog, erro, () -> {
            if (editando) {
                servico.editar(unidade.id(), nome.getValue(), regiao.getValue(), telefone.getValue(),
                        List.of(adicionais.getValue().split(",")));
            } else {
                servico.cadastrar(nome.getValue(), regiao.getValue(), telefone.getValue(),
                        List.of(adicionais.getValue().split(",")));
            }
        }, editando ? "Unidade atualizada." : "Unidade cadastrada.")));
        dialog.open();
    }

    private void abrirPausa(UnidadeResumo unidade) {
        Dialog dialog = dialogo("Pausar recebimento");
        Input motivo = entrada("Motivo de pausa", "");
        Paragraph erro = erroDoDialogo();
        Div corpo = corpo();
        corpo.add(erro, new Campo("Motivo de pausa · até 200 caracteres", motivo));
        dialog.add(corpo);
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.primario("Confirmar pausa", () ->
                executar(dialog, erro, () -> servico.pausar(unidade.id(), motivo.getValue()), "Recebimento pausado.")));
        dialog.open();
    }

    private void confirmarExclusao(UnidadeResumo unidade) {
        Dialog dialog = dialogo("Excluir unidade");
        Paragraph erro = erroDoDialogo();
        dialog.add(erro, new Paragraph("Excluir " + unidade.nome()
                + "? A unidade e sua equipe saem das listas. O histórico de pedidos será preservado."));
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Confirmar exclusão", () ->
                executar(dialog, erro, () -> servico.excluir(unidade.id()), "Unidade excluída.")));
        dialog.open();
    }

    private void confirmarDesativacao(UnidadeResumo unidade) {
        Dialog dialog = dialogo("Desativar unidade");
        Paragraph erro = erroDoDialogo();
        Div corpo = corpo();
        corpo.add(erro, new Paragraph("Desativar " + unidade.nome() + "? O cadastro continuará disponível para consulta."));
        dialog.add(corpo);
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Confirmar desativação", () ->
                executar(dialog, erro, () -> servico.desativar(unidade.id()), "Unidade desativada.")));
        dialog.open();
    }

    private void executar(Dialog dialog, Paragraph erro, Runnable operacao, String mensagem) {
        try {
            operacao.run();
        } catch (RegraDeNegocioException recusa) {
            erro.setClassName("aviso-erro");
            erro.setText(recusa.getMessage());
            erro.setVisible(true);
            return;
        }
        if (dialog != null) {
            dialog.close();
        }
        recarregar();
        aviso.setClassName("aviso-ok");
        aviso.setText(mensagem);
        aviso.setVisible(true);
    }

    private static Dialog dialogo(String titulo) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(titulo);
        return dialog;
    }

    private static String coberturaAdicional(UnidadeResumo unidade) {
        return unidade.regioesAdicionais().isEmpty() ? "—" : String.join(", ", unidade.regioesAdicionais());
    }

    private static Div corpo() {
        Div corpo = new Div();
        corpo.addClassName("card-corpo");
        return corpo;
    }

    private static Input entrada(String rotulo, String valor) {
        Input entrada = Entradas.texto();
        entrada.setAriaLabel(rotulo);
        entrada.setValue(valor);
        return entrada;
    }

    private static Paragraph erroDoDialogo() {
        Paragraph erro = new Paragraph();
        erro.getElement().setAttribute("role", "alert");
        erro.setVisible(false);
        return erro;
    }

    private static Span cadastro(UnidadeResumo unidade) {
        return unidade.ativa() ? Badge.ok("ativa") : Badge.neutro("inativa");
    }

    private static Span recebimento(UnidadeResumo unidade) {
        if (!unidade.ativa()) {
            return Badge.neutro("indisponível");
        }
        return unidade.disponivel() ? Badge.ok("disponível") : Badge.alerta("pausado");
    }

}
