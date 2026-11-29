package br.edu.cesar.filafood.apresentacao.fidelidade;

import br.edu.cesar.filafood.apresentacao.layout.*;
import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeServicoAplicacao;
import br.edu.cesar.filafood.dominio.fidelidade.*;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.UUID;
import org.springframework.core.env.Environment;

@Route(value = "fidelidade", layout = MainLayout.class)
@PageTitle("FilaFood — Minha fidelidade")
public class FidelidadeRota extends Div {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("America/Recife"));
    private final FidelidadeServicoAplicacao servico;
    private final Environment ambiente;
    private final Paragraph aviso = new Paragraph();
    private final Div conteudo = new Div();

    public FidelidadeRota(FidelidadeServicoAplicacao servico, Environment ambiente) {
        this.servico = servico; this.ambiente = ambiente;
        add(new Cabecalho("Minha fidelidade", "Saldo, recompensas e histórico de pontos."));
        if (!DemonstracaoDaFidelidade.habilitada(ambiente)) {
            add(new Paragraph("Esta tela está disponível apenas na demonstração local (perfil dev).")); return;
        }
        add(new Paragraph("Cliente de demonstração: " + DemonstracaoDaFidelidade.CLIENTE), aviso,
                Acao.claro("Atualizar", this::recarregar), conteudo);
        recarregar();
    }
    private void recarregar() {
        DemonstracaoDaFidelidade.exigir(ambiente);
        var conta = servico.consultarConta(DemonstracaoDaFidelidade.CLIENTE);
        conteudo.removeAll();
        conteudo.add(new H2(conta.saldo() + " pontos disponíveis"));
        var catalogo = new Tabela("Recompensa", "Quantidade", "Custo", "Ação");
        var ofertas = servico.catalogo();
        for (var estado : ofertas) {
            var oferta = estado.oferta();
            var botao = Acao.primario("Resgatar", () -> confirmarResgate(oferta));
            botao.setEnabled(conta.saldo() >= oferta.custoEmPontos());
            catalogo.linha(new Span(oferta.nome()), new Span(String.valueOf(oferta.quantidade())),
                    new Span(oferta.custoEmPontos() + " pontos"), botao);
        }
        conteudo.add(new H2("Catálogo de recompensas"));
        conteudo.add(ofertas.isEmpty() ? new Paragraph("Nenhuma recompensa ativa no momento.") : catalogo);
        conteudo.add(new H2("Meus resgates"));
        var resgates = new Tabela("Recompensa", "Pontos utilizados", "Estado", "Data", "Ação");
        conta.resgates().values().stream().sorted(Comparator.comparing(Resgate::confirmadoEm).reversed().thenComparing(Resgate::id)).forEach(r -> {
            Div acoes = new Div();
            if (r.estado() == Resgate.Estado.PENDENTE) acoes.add(Acao.link("Cancelar resgate", () -> confirmarCancelamento(r)));
            resgates.linha(new Span(r.oferta().nome()), new Span(String.valueOf(r.oferta().custoEmPontos())),
                    new Span(r.estado().name()), new Span(DATA.format(r.confirmadoEm())), acoes);
        });
        conteudo.add(conta.resgates().isEmpty() ? new Paragraph("Você ainda não resgatou recompensas.") : resgates);
        conteudo.add(new H2("Extrato de pontos"));
        var extrato = new Tabela("Data", "Movimentação", "Pontos", "Referência");
        for (var m : conta.extrato().reversed()) {
            String tipo = switch(m.tipo()) {
                case CREDITO_POR_ENTREGA -> "Crédito por entrega";
                case DEBITO_POR_RESGATE -> "Resgate de recompensa";
                case DEVOLUCAO_DO_RESGATE -> "Devolução por cancelamento";
            };
            String sinal = m.tipo() == MovimentacaoDePontos.Tipo.DEBITO_POR_RESGATE ? "−" : "+";
            extrato.linha(new Span(DATA.format(m.dataHora())), new Span(tipo), new Span(sinal + m.pontos()), new Span(m.origem()));
        }
        conteudo.add(conta.extrato().isEmpty() ? new Paragraph("Ainda não há movimentações.") : extrato);
    }
    private void confirmarResgate(OfertaDaRecompensa oferta) {
        // A chave nasce ao abrir a confirmação e permanece a mesma em caso de nova tentativa.
        String id = UUID.randomUUID().toString();
        confirmar("Resgatar " + oferta.nome() + " por " + oferta.custoEmPontos() + " pontos?",
                () -> servico.resgatar(DemonstracaoDaFidelidade.CLIENTE, id, oferta.recompensaId()),
                "Resgate registrado. A recompensa está pendente de vinculação a um pedido.");
    }
    private void confirmarCancelamento(Resgate resgate) {
        confirmar("Cancelar este resgate e devolver " + resgate.oferta().custoEmPontos() + " pontos?",
                () -> servico.cancelarResgate(DemonstracaoDaFidelidade.CLIENTE, resgate.id()),
                "Cancelamento processado. Os pontos foram devolvidos uma única vez.");
    }
    private void confirmar(String pergunta, Runnable acao, String sucesso) {
        Dialog dialogo = new Dialog();
        Paragraph erro = new Paragraph();
        boolean[] concluida = { false };
        var confirmar = Acao.primario("Confirmar", () -> {
            if (concluida[0]) return;
            try {
                DemonstracaoDaFidelidade.exigir(ambiente); acao.run(); concluida[0] = true;
                dialogo.close(); aviso.setText(sucesso); recarregar();
            } catch (RegraDeNegocioException e) { erro.setText(e.getMessage()); }
        });
        dialogo.add(new Paragraph(pergunta), erro, confirmar, Acao.claro("Voltar", dialogo::close));
        dialogo.open();
    }
}
