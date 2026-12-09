package br.edu.cesar.filafood.apresentacao.recorrencia;

import br.edu.cesar.filafood.aplicacao.recorrencia.*;
import br.edu.cesar.filafood.aplicacao.atendimento.pedido.*;
import br.edu.cesar.filafood.apresentacao.atendimento.pedido.*;
import br.edu.cesar.filafood.apresentacao.layout.*;
import br.edu.cesar.filafood.dominio.recorrencia.*;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.router.*;
import java.time.*;
import java.time.format.TextStyle;
import java.util.*;

@Route(value = "meus-planos", layout = MainLayout.class)
@PageTitle("FilaFood — Meus planos")
public class PlanosRecorrentesRota extends Div {
    private static final ZoneId FUSO = ZoneId.of("America/Recife");
    private final RecorrenciaServicoAplicacao controles;
    private final PedidosRecorrentesServicoAplicacao geracao;
    private final PedidoClienteServicoAplicacao pedidos;
    private final SessaoDoCliente cliente;
    private final br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao fidelidade;
    private final Div conteudo = new Div();
    private final Paragraph aviso = new Paragraph();
    public PlanosRecorrentesRota(RecorrenciaServicoAplicacao controles, PedidosRecorrentesServicoAplicacao geracao,
            PedidoClienteServicoAplicacao pedidos, SessaoDoCliente cliente, br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao fidelidade) {
        this.controles = controles; this.geracao = geracao; this.pedidos = pedidos; this.cliente = cliente; this.fidelidade = fidelidade;
        add(new Cabecalho("Meus planos", "Pedidos recorrentes vinculados ao cliente desta sessão."),
                new Paragraph("Os preços são consultados no momento da geração. O limite cobre os produtos; a taxa de entrega é adicional. Horários de Recife."),
                Acao.primario("Novo plano", this::novo), Acao.claro("Atualizar", this::recarregar),
                new RouterLink("Meus pedidos", MeusPedidosRota.class), aviso, conteudo);
        recarregar();
    }
    private void recarregar() {
        conteudo.removeAll();
        var planos = controles.listar(cliente.id().toString());
        if (planos.isEmpty()) conteudo.add(new Paragraph("Você ainda não tem planos recorrentes."));
        for (var plano : planos) {
            Div card = new Div(new H2(plano.nome()), new Paragraph("Estado: " + plano.estado()
                    + " • Limite dos produtos: R$ " + plano.limiteProdutos()),
                    new Paragraph("Geração às " + plano.agenda().geracao() + "; janela da refeição: "
                            + plano.agenda().janelaInicio() + "–" + plano.agenda().janelaFim() + ". A janela é uma preferência, não uma garantia de entrega."));
            var situacao = geracao.situacao(cliente.id(), plano.id());
            if (situacao.isEmpty()) card.add(new Paragraph("Plano antigo sem dados de entrega. Cancele-o e cadastre um novo para gerar pedidos reais."));
            else {
                var s = situacao.orElseThrow();
                card.add(new Paragraph(s.entrega().endereco() + " — " + s.entrega().regiao()));
                if (s.ultimoErro() != null) card.add(new Paragraph(s.ultimoErro() + " Última tentativa: " + s.tentativaEm().atZone(FUSO)));
            }
            if (plano.estado() != PlanoRecorrente.Estado.CANCELADO) {
                if (plano.estado() == PlanoRecorrente.Estado.ATIVO)
                    card.add(Acao.claro("Pausar", () -> confirmar("Pausar o plano? Pedidos já gerados não serão cancelados.", () -> controles.pausar(cliente.id().toString(), plano.id()))));
                else card.add(Acao.claro("Retomar", () -> agir(() -> controles.retomar(cliente.id().toString(), plano.id()))));
                card.add(Acao.perigo("Cancelar plano", () -> confirmarCancelamento(plano.id())));
                DatePicker pulo = new DatePicker("Data a pular");
                pulo.setMin(LocalDate.now(FUSO));
                card.add(pulo, Acao.claro("Pular data", () -> agir(() -> {
                    if (pulo.getValue() == null) throw new RegraDeRecorrenciaException("selecione a data a pular");
                    confirmar("Pular apenas " + pulo.getValue() + "? O plano continuará ativo e as outras datas serão mantidas.", () -> controles.pular(cliente.id().toString(), plano.id(), pulo.getValue()));
                })));
            }
            if (situacao.isPresent() && plano.estado() != PlanoRecorrente.Estado.CANCELADO) {
                var resgates = fidelidade.consultarConta(cliente.id().toString()).resgates();
                ComboBox<String> escolha = new ComboBox<>("Recompensa para o próximo pedido gerado");
                escolha.setItems(resgates.values().stream().filter(v -> v.estado() == br.edu.cesar.filafood.dominio.fidelidade.Resgate.Estado.PENDENTE).map(v -> v.id()).toList());
                escolha.setItemLabelGenerator(id -> resgates.get(id).oferta().nome() + " — " + id.substring(0, Math.min(8, id.length())));
                escolha.setClearButtonVisible(true);
                var marcada = situacao.orElseThrow().resgateId();
                if (marcada != null && resgates.containsKey(marcada) && resgates.get(marcada).estado() == br.edu.cesar.filafood.dominio.fidelidade.Resgate.Estado.PENDENTE) escolha.setValue(marcada);
                card.add(escolha, Acao.claro("Salvar escolha", () -> agir(() -> geracao.escolherResgate(cliente.id(), plano.id(), escolha.getValue()))),
                        new Paragraph("Opcional: use um resgate pendente de Minha fidelidade. Vale para um pedido e será conferido novamente na geração. Limpar e salvar remove a escolha."));
            }
            var proximas = PlanoRecorrente.reconstituir(plano).proximasOcorrencias(Instant.now(), 3);
            if (!proximas.isEmpty()) card.add(new Paragraph("Próximas gerações: "
                    + proximas.stream().map(i -> i.atZone(plano.agenda().fuso()).toLocalDateTime().toString()).toList()));
            Tabela historico = new Tabela("Data", "Resultado", "Produtos", "Pedido / motivo");
            for (var o : plano.ocorrencias()) {
                Div detalhe = new Div();
                if (o.pedidoId() != null) detalhe.add(new RouterLink("Ver pedido", DetalhePedidoRota.class, o.pedidoId()));
                else detalhe.add(new Span(o.motivo() == null ? "—" : o.motivo()));
                historico.linha(new Span(o.chave().data().toString()), new Span(o.estado().name()),
                        new Span("R$ " + o.totalProdutos()), detalhe);
            }
            card.add(historico); conteudo.add(card);
        }
    }
    private void agir(Runnable acao) {
        try { acao.run(); aviso.setText("Plano atualizado."); recarregar(); }
        catch (RegraDeRecorrenciaException e) { aviso.setText(e.getMessage()); }
    }
    private void confirmar(String texto, Runnable acao) {
        Dialog d = new Dialog();
        d.add(new Paragraph(texto), Acao.primario("Confirmar", () -> { agir(acao); d.close(); }), Acao.claro("Voltar", d::close));
        d.open();
    }
    private void confirmarCancelamento(String id) {
        Dialog d = new Dialog();
        d.add(new Paragraph("Cancelar o plano? Os pedidos já gerados permanecem no histórico e precisam ser cancelados individualmente."),
                Acao.perigo("Confirmar cancelamento", () -> { agir(() -> controles.cancelar(cliente.id().toString(), id)); d.close(); }),
                Acao.claro("Voltar", d::close)); d.open();
    }
    private void novo() {
        Dialog d = new Dialog(); d.setWidth("720px");
        TextField nome = new TextField("Nome do plano"); nome.setMaxLength(200);
        TextField pessoa = new TextField("Nome do cliente"); pessoa.setMaxLength(200);
        TextField endereco = new TextField("Endereço de entrega"); endereco.setMaxLength(255);
        TextField regiao = new TextField("Região de entrega"); regiao.setMaxLength(100);
        ComboBox<CatalogoParaPedido> unidade = new ComboBox<>("Unidade");
        unidade.setItemLabelGenerator(CatalogoParaPedido::nomeDaUnidade);
        ComboBox<ProdutoParaPedido> produto = new ComboBox<>("Produto"); produto.setItemLabelGenerator(ProdutoParaPedido::nome);
        IntegerField quantidade = new IntegerField("Quantidade"); quantidade.setMin(1); quantidade.setValue(1);
        List<ItemDoPlano> itens = new ArrayList<>(); Div cesta = new Div();
        regiao.addValueChangeListener(e -> { itens.clear(); cesta.removeAll(); produto.clear(); produto.setItems(List.of()); unidade.clear(); unidade.setItems(pedidos.catalogos(e.getValue().strip(), List.of())); });
        unidade.addValueChangeListener(e -> { itens.clear(); cesta.removeAll(); produto.clear(); produto.setItems(e.getValue() == null ? List.of() : e.getValue().produtos()); });
        Paragraph erro = new Paragraph();
        var adicionar = Acao.claro("Adicionar item", () -> {
            if (produto.getValue() == null || quantidade.getValue() == null || quantidade.getValue() < 1) {
                erro.setText("Selecione produto e quantidade positiva."); return;
            }
            var p = produto.getValue();
            if (itens.stream().anyMatch(i -> i.produtoId().equals(p.id()))) { erro.setText("O produto já está no plano."); return; }
            var item = new ItemDoPlano(p.id(), quantidade.getValue()); itens.add(item);
            Div linha = new Div(new Span(item.quantidade() + " × " + p.nome()));
            linha.add(Acao.link("Remover", () -> { itens.remove(item); cesta.remove(linha); })); cesta.add(linha); erro.setText("");
        });
        CheckboxGroup<DayOfWeek> dias = new CheckboxGroup<>(); dias.setLabel("Dias da semana"); dias.setItems(DayOfWeek.values());
        dias.setItemLabelGenerator(v -> v.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR")));
        DatePicker inicio = new DatePicker("Início"); inicio.setValue(LocalDate.now(FUSO)); inicio.setMin(LocalDate.now(FUSO));
        TimePicker horario = new TimePicker("Gerar pedido às"); horario.setValue(LocalTime.of(10, 0)); horario.setStep(Duration.ofMinutes(1));
        TimePicker janelaInicio = new TimePicker("Início da janela da refeição"); janelaInicio.setValue(LocalTime.of(12, 0));
        TimePicker janelaFim = new TimePicker("Fim da janela da refeição"); janelaFim.setValue(LocalTime.of(13, 0));
        BigDecimalField limite = new BigDecimalField("Limite dos produtos (R$)");
        var salvar = Acao.primario("Revisar plano", () -> {
            try {
                if (inicio.getValue() == null || horario.getValue() == null || janelaInicio.getValue() == null || janelaFim.getValue() == null)
                    throw new RegraDeRecorrenciaException("preencha a data e todos os horários");
                var agenda = new AgendaSemanal(dias.getValue(), inicio.getValue(), horario.getValue(), janelaInicio.getValue(), janelaFim.getValue(), FUSO);
                var dados = new RecorrenciaServicoAplicacao.NovoPlano(nome.getValue(), "entrega", itens, agenda, limite.getValue());
                var entrega = new EntregaDoPlano(pessoa.getValue(), endereco.getValue(), regiao.getValue());
                var previa = new PlanoRecorrente("previa", cliente.id().toString(), dados.nome(), "entrega", dados.itens(), agenda, dados.limiteProdutos(), Instant.now());
                Dialog revisao = new Dialog(); Paragraph falha = new Paragraph();
                revisao.add(new H2("Confirmar " + dados.nome()), new Paragraph(entrega.nomeCliente() + ": " + entrega.endereco() + " — " + entrega.regiao()),
                        new Paragraph("Itens: " + dados.itens().stream().map(i -> i.quantidade() + " × " + unidade.getValue().produtos().stream().filter(p -> p.id().equals(i.produtoId())).findFirst().orElseThrow().nome()).toList()),
                        new Paragraph("Dias: " + agenda.dias() + ". Limite dos produtos: R$ " + dados.limiteProdutos()),
                        new Paragraph("Primeira geração: " + previa.proximasOcorrencias(Instant.now(), 1).getFirst().atZone(FUSO)),
                        new Paragraph("A geração cria pedidos automaticamente. A taxa de entrega é adicional. A janela da refeição é uma preferência, não uma garantia."), falha);
                boolean[] confirmado = {false};
                revisao.add(Acao.primario("Confirmar plano", () -> {
                    if (confirmado[0]) return;
                    try {
                        geracao.cadastrar(cliente.id(), dados, entrega); confirmado[0] = true;
                        revisao.close(); d.close(); aviso.setText("Plano confirmado. A geração automática consulta os planos a cada 30 segundos na configuração padrão."); recarregar();
                    } catch (RegraDeRecorrenciaException | br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException e) { falha.setText(e.getMessage()); }
                }), Acao.claro("Voltar e editar", revisao::close)); revisao.open();
            } catch (RegraDeRecorrenciaException | br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException e) { erro.setText(e.getMessage()); }
        });
        d.add(new H2("Novo plano recorrente"), nome, pessoa, endereco, regiao, unidade, produto, quantidade, adicionar, cesta,
                dias, inicio, horario, janelaInicio, janelaFim, limite,
                new Paragraph("Confirmar autoriza pedidos nos dias e horários escolhidos. Não recuperamos dias passados nem horários anteriores à confirmação ou retomada. Sem cupom automático. Você pode escolher uma recompensa pendente após confirmar o plano."),
                erro, salvar, Acao.claro("Voltar", d::close)); d.open();
    }
}
