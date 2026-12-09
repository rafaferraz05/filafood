package br.edu.cesar.filafood.apresentacao.atendimento.funcionario;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.atendimento.funcionario.DadosDoFuncionario;
import br.edu.cesar.filafood.aplicacao.atendimento.funcionario.FuncionarioResumo;
import br.edu.cesar.filafood.aplicacao.atendimento.funcionario.GestaoDeFuncionarios;
import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeResumo;
import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeServicoAplicacao;
import br.edu.cesar.filafood.apresentacao.config.UnidadeDeDemonstracao;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Busca;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.apresentacao.layout.Telefones;
import br.edu.cesar.filafood.dominio.atendimento.Funcionario;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;

@Route(value = "funcionarios", layout = MainLayout.class)
@PageTitle("FilaFood · Funcionários")
public class FuncionariosRota extends Div {

    private final GestaoDeFuncionarios gestao;
    private final Select<UnidadeResumo> seletor = new Select<>();
    private final Busca busca = new Busca("Buscar por nome");
    private final Div lista = new Div();
    private final Paragraph aviso = new Paragraph();
    private List<FuncionarioResumo> funcionarios = List.of();

    public FuncionariosRota(GestaoDeFuncionarios gestao, UnidadeServicoAplicacao unidades, SessaoDoGestor sessao) {
        this.gestao = gestao;
        seletor.setLabel("Unidade do gestor (demonstração)");
        seletor.setItemLabelGenerator(UnidadeResumo::nome);
        List<UnidadeResumo> cadastradas = unidades.listar();
        seletor.setItems(cadastradas);
        UUID id = sessao.atual().orElse(UUID.fromString(UnidadeDeDemonstracao.ID));
        UnidadeResumo inicial = cadastradas.stream().filter(unidade -> unidade.id().equals(id)).findFirst()
                .orElse(cadastradas.isEmpty() ? null : cadastradas.getFirst());
        if (inicial != null) {
            seletor.setValue(inicial);
            sessao.selecionar(inicial.id());
        }

        busca.campo().setAriaLabel("Buscar por nome");
        busca.campo().setValueChangeMode(ValueChangeMode.LAZY);
        busca.campo().addValueChangeListener(evento -> renderizarLista());
        aviso.getElement().setAttribute("role", "status");
        aviso.setVisible(false);

        NativeButton novo = Acao.primario("Novo funcionário", () -> abrirFormulario(seletor.getValue(), null));
        novo.setEnabled(inicial != null);
        seletor.addValueChangeListener(evento -> {
            UnidadeResumo unidade = evento.getValue();
            if (unidade != null) {
                sessao.selecionar(unidade.id());
                aviso.setVisible(false);
                recarregar();
            }
        });

        Div barra = new Div(seletor, busca, novo);
        barra.addClassName("barra");
        add(new Cabecalho("Funcionários", "Consulte e mantenha os cadastros da unidade."), aviso, barra, lista);
        recarregar();
    }

    private void recarregar() {
        UnidadeResumo unidade = seletor.getValue();
        funcionarios = unidade == null ? List.of() : gestao.listar(unidade.id());
        renderizarLista();
    }

    private void renderizarLista() {
        String termo = busca.campo().getValue().strip().toLowerCase(Locale.ROOT);
        List<FuncionarioResumo> filtrados = funcionarios.stream()
                .filter(funcionario -> funcionario.nome().toLowerCase(Locale.ROOT).contains(termo)).toList();
        lista.removeAll();
        if (filtrados.isEmpty()) {
            String mensagem = seletor.getValue() == null ? "Cadastre uma unidade para gerenciar funcionários."
                    : termo.isEmpty() ? "Nenhum funcionário cadastrado nesta unidade." : "Nenhum funcionário encontrado.";
            Div vazio = new Div(new Span(mensagem));
            vazio.addClassName("vazio");
            lista.add(vazio);
            return;
        }

        UnidadeResumo unidade = seletor.getValue();
        Tabela tabela = new Tabela("ID", "Nome", "Função", "Telefone", "Estado", "Ações");
        tabela.addClassName("tabela-rolavel");
        for (FuncionarioResumo funcionario : filtrados) {
            String id = funcionario.id().toString();
            Span codigo = new Span(id.substring(id.length() - 8));
            codigo.getElement().setAttribute("title", id);
            tabela.linha(codigo, Acao.link(funcionario.nome(), () -> tentar(aviso, () -> abrirDetalhes(unidade,
                    gestao.obter(unidade.id(), funcionario.id())))), new Span(funcionario.funcao()),
                    new Span(Telefones.formatado(funcionario.telefone())), estado(funcionario), acoes(unidade, funcionario));
        }
        lista.add(tabela);
    }

    private Div acoes(UnidadeResumo unidade, FuncionarioResumo funcionario) {
        Div acoes = new Div(Acao.link("Editar", () -> tentar(aviso, () -> abrirFormulario(unidade,
                gestao.obter(unidade.id(), funcionario.id())))));
        acoes.addClassName("acoes");
        acoes.add(Acao.apagada("Excluir", () -> confirmarExclusao(unidade, funcionario)));
        if (funcionario.ativo()) {
            acoes.add(Acao.apagada("Desativar", () -> confirmarDesativacao(unidade, funcionario)));
        } else {
            acoes.add(Acao.link("Reativar", () -> executar(null, aviso,
                    () -> gestao.reativar(unidade.id(), funcionario.id()), "Funcionário reativado.")));
        }
        return acoes;
    }

    private void abrirDetalhes(UnidadeResumo unidade, FuncionarioResumo funcionario) {
        Dialog dialog = dialogo(funcionario.nome());
        Div corpo = corpo();
        corpo.add(new Paragraph("ID: " + funcionario.id()), new Paragraph("Unidade: " + unidade.nome()),
                new Paragraph("Função: " + funcionario.funcao()),
                new Paragraph("Telefone: " + Telefones.formatado(funcionario.telefone())), estado(funcionario));
        dialog.add(corpo);
        dialog.getFooter().add(Acao.claro("Fechar", dialog::close));
        dialog.open();
    }

    private void abrirFormulario(UnidadeResumo unidade, FuncionarioResumo funcionario) {
        boolean editando = funcionario != null;
        Dialog dialog = dialogo(editando ? "Editar funcionário" : "Novo funcionário");
        Input nome = entrada("Nome do funcionário", editando ? funcionario.nome() : "");
        Select<String> funcao = new Select<>();
        funcao.setAriaLabel("Função");
        funcao.setItems(Funcionario.FUNCOES);
        funcao.setPlaceholder("Selecione");
        if (editando) {
            funcao.setValue(funcionario.funcao());
        }
        Input telefone = entrada("Telefone", editando && !funcionario.telefone().isEmpty()
                ? Telefones.formatado(funcionario.telefone()) : "");
        telefone.setPlaceholder("(81) 99999-1234");
        Input vinculo = entrada("Unidade", unidade.nome());
        vinculo.setReadOnly(true);
        Paragraph erro = erroDoDialogo();
        Div corpo = corpo();
        corpo.add(erro, new Campo("Nome · até 100 caracteres", nome), new Campo("Função", funcao),
                new Campo("Telefone (opcional)", telefone), new Campo("Unidade", vinculo));
        dialog.add(corpo);
        dialog.getFooter().add(Acao.claro("Cancelar", dialog::close), Acao.primario("Salvar", () -> executar(dialog, erro, () -> {
            DadosDoFuncionario dados = new DadosDoFuncionario(nome.getValue(), funcao.getValue(), telefone.getValue());
            if (editando) {
                gestao.editar(unidade.id(), funcionario.id(), dados);
            } else {
                gestao.cadastrar(unidade.id(), dados);
            }
        }, editando ? "Funcionário atualizado." : "Funcionário cadastrado.")));
        dialog.open();
    }

    private void confirmarExclusao(UnidadeResumo unidade, FuncionarioResumo funcionario) {
        Dialog dialog = dialogo("Excluir funcionário");
        Paragraph erro = erroDoDialogo();
        dialog.add(erro, new Paragraph("Excluir " + funcionario.nome()
                + "? O cadastro sairá da lista. O histórico será preservado."));
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Confirmar exclusão", () ->
                executar(dialog, erro, () -> gestao.excluir(unidade.id(), funcionario.id()), "Funcionário excluído.")));
        dialog.open();
    }

    private void confirmarDesativacao(UnidadeResumo unidade, FuncionarioResumo funcionario) {
        Dialog dialog = dialogo("Desativar funcionário");
        Paragraph erro = erroDoDialogo();
        Div corpo = corpo();
        corpo.add(erro, new Paragraph("Desativar " + funcionario.nome() + "? O cadastro continuará disponível para consulta."));
        dialog.add(corpo);
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Confirmar desativação", () ->
                executar(dialog, erro, () -> gestao.desativar(unidade.id(), funcionario.id()), "Funcionário desativado.")));
        dialog.open();
    }

    private void executar(Dialog dialog, Paragraph erro, Runnable operacao, String mensagem) {
        tentar(erro, () -> {
            operacao.run();
            if (dialog != null) {
                dialog.close();
            }
            recarregar();
            aviso.setClassName("aviso-ok");
            aviso.setText(mensagem);
            aviso.setVisible(true);
        });
    }

    private static void tentar(Paragraph erro, Runnable operacao) {
        try {
            operacao.run();
        } catch (RegraDeNegocioException recusa) {
            erro.setClassName("aviso-erro");
            erro.setText(recusa.getMessage());
            erro.setVisible(true);
        }
    }

    private static Dialog dialogo(String titulo) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(titulo);
        return dialog;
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

    private static Span estado(FuncionarioResumo funcionario) {
        return funcionario.ativo() ? Badge.ok("ativo") : Badge.neutro("inativo");
    }
}
