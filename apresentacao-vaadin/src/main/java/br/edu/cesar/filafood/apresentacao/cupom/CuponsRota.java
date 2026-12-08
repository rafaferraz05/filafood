package br.edu.cesar.filafood.apresentacao.cupom;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import br.edu.cesar.filafood.aplicacao.cupom.CupomResumo;
import br.edu.cesar.filafood.aplicacao.cupom.CupomServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.cupom.UnidadeDoCupom;
import br.edu.cesar.filafood.apresentacao.layout.Acao;
import br.edu.cesar.filafood.apresentacao.layout.Badge;
import br.edu.cesar.filafood.apresentacao.layout.Busca;
import br.edu.cesar.filafood.apresentacao.layout.Cabecalho;
import br.edu.cesar.filafood.apresentacao.layout.Campo;
import br.edu.cesar.filafood.apresentacao.layout.Entradas;
import br.edu.cesar.filafood.apresentacao.layout.MainLayout;
import br.edu.cesar.filafood.apresentacao.layout.Tabela;
import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.cupom.DadosDoCupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.TipoDeCupom;

/** Tela Cupons (F10 RN 1): cadastro, edição, desativação e reativação dos cupons da rede. */
@Route(value = "cupons", layout = MainLayout.class)
@PageTitle("FilaFood · Cupons")
public class CuponsRota extends Div {

    private static final String TODOS = "Estado: todos";

    private final CupomServicoAplicacao servico;
    private final Cabecalho cabecalho = new Cabecalho("Cupons",
            "Cupons de desconto da rede que o cliente informa no pedido.");
    private final Busca busca = new Busca("Buscar por código");
    private final Select<String> filtro = new Select<>();
    private final Div lista = new Div();
    private final Paragraph aviso = Formatos.aviso();
    private List<CupomResumo> cupons = List.of();

    public CuponsRota(CupomServicoAplicacao servico) {
        this.servico = servico;
        busca.campo().addValueChangeListener(evento -> render());
        filtro.setItems(TODOS, "Estado: ativo", "Estado: expirado", "Estado: desativado");
        filtro.setValue(TODOS);
        filtro.setAriaLabel("Filtro por estado");
        filtro.addClassName("filtro");
        filtro.setWidth("210px");
        filtro.addValueChangeListener(evento -> render());

        Div barra = new Div(busca, filtro, Acao.primario("Novo cupom", () -> abrirFormulario(null)));
        barra.addClassName("barra");
        add(cabecalho, aviso, barra, lista,
                Formatos.rodape("O código é único na rede. Cupom desativado não é aceito em novos pedidos, mantém o "
                        + "histórico de usos e pode ser reativado. Usos são os pedidos que aplicaram o cupom e cujo uso "
                        + "não foi liberado."));
        recarregar();
    }

    private void recarregar() {
        cupons = servico.listar();
        render();
    }

    private void render() {
        String termo = busca.campo().getValue() == null ? "" : busca.campo().getValue().strip().toUpperCase();
        String situacao = filtro.getValue() == null || TODOS.equals(filtro.getValue()) ? ""
                : filtro.getValue().replace("Estado: ", "");
        List<CupomResumo> filtrados = cupons.stream()
                .filter(cupom -> termo.isEmpty() || cupom.codigo().contains(termo))
                .filter(cupom -> situacao.isEmpty() || cupom.situacao().equals(situacao))
                .toList();

        lista.removeAll();
        long ativos = cupons.stream().filter(c -> "ativo".equals(c.situacao())).count();
        cabecalho.badges(Badge.neutro(cupons.size() + (cupons.size() == 1 ? " cupom" : " cupons")),
                Badge.ok(ativos + (ativos == 1 ? " ativo" : " ativos")));
        if (filtrados.isEmpty()) {
            Paragraph vazio = new Paragraph(cupons.isEmpty() ? "Nenhum cupom cadastrado. Use Novo cupom para criar o primeiro."
                    : "Nenhum cupom para os filtros escolhidos.");
            vazio.addClassName("vazio-nota");
            lista.add(vazio);
            return;
        }
        Tabela tabela = new Tabela("Cupom", "Desconto", "Validade", "Valor mínimo", "Usos", "Estado", "Ações");
        for (CupomResumo cupom : filtrados) {
            Div acoes = new Div(Acao.link("Editar", () -> abrirFormulario(cupom)));
            acoes.addClassName("acoes");
            if (cupom.ativo()) {
                acoes.add(Acao.apagada("Desativar", () -> confirmarDesativacao(cupom)));
            } else {
                acoes.add(Acao.link("Reativar", () -> executar(() -> servico.reativar(cupom.id()),
                        "Cupom " + cupom.codigo() + " reativado.")));
            }
            Span codigo = Formatos.duasLinhas(cupom.codigo(), String.join(" e ", cupom.unidades())
                    + (cupom.somentePrimeiroPedido() ? " · só no 1º pedido" : ""));
            codigo.addClassName("destaque");
            tabela.linha(codigo, Formatos.duasLinhas(desconto(cupom), cupom.tipo()),
                    Formatos.duasLinhas("até " + Formatos.data(cupom.fim()), "desde " + Formatos.data(cupom.inicio())),
                    new Span(Formatos.dinheiro(cupom.valorMinimo())),
                    Formatos.duasLinhas(cupom.usos() + " de " + cupom.limiteTotal(), cupom.limitePorCliente() + " por cliente"),
                    estado(cupom.situacao()), acoes);
        }
        lista.add(tabela);
    }

    private void abrirFormulario(CupomResumo existente) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(existente == null ? "Novo cupom" : "Editar cupom " + existente.codigo());
        DadosDoCupom dados = existente == null ? null : servico.dados(existente.id());

        Input codigo = entrada("Código", dados == null ? "" : dados.codigo());
        Select<TipoDeCupom> tipo = new Select<>();
        tipo.setItems(TipoDeCupom.values());
        tipo.setItemLabelGenerator(TipoDeCupom::rotulo);
        tipo.setAriaLabel("Tipo");
        tipo.setValue(dados == null ? TipoDeCupom.VALOR_FIXO : dados.tipo());
        Input valor = entrada("Valor", dados == null ? "" : texto(dados.valor()));
        Input maximo = entrada("Desconto máximo", dados == null || dados.descontoMaximo() == null ? ""
                : texto(dados.descontoMaximo()));
        Input inicio = entrada("Válido de", dados == null ? "" : Formatos.data(dados.inicio()));
        Input fim = entrada("Válido até", dados == null ? "" : Formatos.data(dados.fim()));
        inicio.setPlaceholder("dd/mm/aaaa");
        fim.setPlaceholder("dd/mm/aaaa");
        Input minimo = entrada("Valor mínimo do subtotal", dados == null ? "0,00" : texto(dados.valorMinimo()));
        Input limiteTotal = entrada("Limite total de usos", dados == null ? "" : String.valueOf(dados.limiteTotal()));
        Input limitePorCliente = entrada("Limite por cliente", dados == null ? "1"
                : String.valueOf(dados.limitePorCliente()));
        Div unidades = new Div();
        unidades.addClassName("linha-campos-2");
        Map<String, Checkbox> marcadas = new java.util.LinkedHashMap<>();
        for (UnidadeDoCupom unidade : servico.unidades()) {
            Checkbox marca = new Checkbox(unidade.nome());
            marca.setValue(dados != null && dados.unidades().contains(unidade.id()));
            marcadas.put(unidade.id(), marca);
            unidades.add(marca);
        }
        Checkbox primeiroPedido = new Checkbox("só no primeiro pedido do cliente");
        primeiroPedido.setValue(dados != null && dados.somentePrimeiroPedido());

        Paragraph recusa = Formatos.aviso();
        Div valores = new Div(new Campo("Valor", valor), new Campo("Desconto máximo (opcional)", maximo));
        valores.addClassName("linha-campos-2");
        Div validade = new Div(new Campo("Válido de", inicio), new Campo("Válido até", fim));
        validade.addClassName("linha-campos-2");
        Div limites = new Div(new Campo("Limite total de usos", limiteTotal), new Campo("Limite por cliente",
                limitePorCliente));
        limites.addClassName("linha-campos-2");
        Div corpo = new Div(recusa, new Campo("Código", codigo), new Campo("Tipo", tipo), valores, validade,
                new Campo("Valor mínimo do subtotal", minimo), limites, new Campo("Unidades onde vale", unidades),
                new Campo("Restrição", primeiroPedido));
        corpo.addClassName("card-corpo");
        dialog.add(corpo);
        dialog.getFooter().add(Acao.claro("Cancelar", dialog::close), Acao.primario("Salvar cupom", () -> {
            try {
                Set<String> ondeVale = new LinkedHashSet<>();
                marcadas.forEach((id, marca) -> {
                    if (Boolean.TRUE.equals(marca.getValue())) {
                        ondeVale.add(id);
                    }
                });
                DadosDoCupom novos = new DadosDoCupom(codigo.getValue(), tipo.getValue(), Formatos.lerValor(valor.getValue()),
                        Formatos.lerData(inicio.getValue()), Formatos.lerData(fim.getValue()),
                        Formatos.lerValor(minimo.getValue()), Formatos.lerInteiro(limiteTotal.getValue()),
                        Formatos.lerInteiro(limitePorCliente.getValue()), ondeVale, Formatos.lerValor(maximo.getValue()),
                        Boolean.TRUE.equals(primeiroPedido.getValue()));
                CupomResumo salvo = existente == null ? servico.cadastrar(novos) : servico.editar(existente.id(), novos);
                dialog.close();
                Formatos.mostrarSucesso(aviso, (existente == null ? "Cupom cadastrado: " : "Cupom editado: ")
                        + salvo.codigo() + ".");
                recarregar();
            } catch (RegraDeNegocioException | NumberFormatException erro) {
                Formatos.mostrarErro(recusa, erro.getMessage());
            }
        }));
        dialog.open();
    }

    private void confirmarDesativacao(CupomResumo cupom) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Desativar " + cupom.codigo());
        dialog.add(new Paragraph("O cupom deixa de ser aceito em novos pedidos e mantém os " + cupom.usos()
                + " usos registrados. Ele pode ser reativado depois."));
        dialog.getFooter().add(Acao.claro("Voltar", dialog::close), Acao.perigo("Desativar cupom", () -> {
            dialog.close();
            executar(() -> servico.desativar(cupom.id()), "Cupom " + cupom.codigo() + " desativado.");
        }));
        dialog.open();
    }

    private void executar(Runnable acao, String sucesso) {
        try {
            acao.run();
            Formatos.mostrarSucesso(aviso, sucesso);
            recarregar();
        } catch (RegraDeNegocioException erro) {
            Formatos.mostrarErro(aviso, erro.getMessage());
        }
    }

    private static String desconto(CupomResumo cupom) {
        if (TipoDeCupom.PERCENTUAL.rotulo().equals(cupom.tipo())) {
            String percentual = cupom.valor().stripTrailingZeros().toPlainString().replace('.', ',') + "%";
            return cupom.descontoMaximo().map(maximo -> percentual + ", até " + Formatos.dinheiro(maximo)).orElse(percentual);
        }
        return Formatos.dinheiro(cupom.valor());
    }

    private static Span estado(String situacao) {
        return switch (situacao) {
            case "ativo" -> Badge.ok("ativo");
            case "expirado" -> Badge.repor("expirado");
            default -> Badge.neutro("desativado");
        };
    }

    private static Input entrada(String rotulo, String valor) {
        Input campo = Entradas.texto();
        campo.setAriaLabel(rotulo);
        campo.setValue(valor == null ? "" : valor);
        return campo;
    }

    private static String texto(BigDecimal valor) {
        return valor.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }
}
