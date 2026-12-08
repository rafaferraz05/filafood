package br.edu.cesar.filafood.aplicacao.cupom;

import br.edu.cesar.filafood.dominio.cupom.pedido.ItemSolicitado;

import br.edu.cesar.filafood.dominio.fidelidade.OfertaDaRecompensa;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.dominio.cardapio.Produto;
import br.edu.cesar.filafood.dominio.cardapio.ProdutosDoCardapio;
import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.pedido.ItemComPreco;
import br.edu.cesar.filafood.dominio.cupom.pedido.Modalidade;
import br.edu.cesar.filafood.dominio.cupom.pedido.MontagemDoPedido;
import br.edu.cesar.filafood.dominio.cupom.pedido.PedidoMontado;
import br.edu.cesar.filafood.dominio.cupom.pedido.ProdutoParaVenda;
import br.edu.cesar.filafood.dominio.cupom.total.CalculoDoTotal;
import br.edu.cesar.filafood.dominio.cupom.total.TaxaEstimada;
import br.edu.cesar.filafood.dominio.cupom.total.TotalDoPedido;
import br.edu.cesar.filafood.dominio.cupom.uso.AplicacaoDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.PedidoParaCupom;
import br.edu.cesar.filafood.dominio.entrega.Coordenada;
import br.edu.cesar.filafood.dominio.entrega.entrega.Entrega;
import br.edu.cesar.filafood.dominio.entrega.entrega.EntregaRepositorio;
import br.edu.cesar.filafood.dominio.entrega.zona.EscolhaDaZona;
import br.edu.cesar.filafood.dominio.entrega.zona.PoliticaDeTaxa;
import br.edu.cesar.filafood.dominio.entrega.zona.ZonaDeEntrega;
import br.edu.cesar.filafood.dominio.entrega.zona.ZonaDeEntregaRepositorio;
import br.edu.cesar.filafood.dominio.estoque.ficha.FichaTecnicaRepositorio;
import br.edu.cesar.filafood.dominio.estoque.ficha.ProdutoId;
import br.edu.cesar.filafood.dominio.preparo.configuracao.ConfiguracaoRepositorio;
import br.edu.cesar.filafood.dominio.preparo.fila.Destino;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinha;
import br.edu.cesar.filafood.dominio.preparo.fila.PedidoNaCozinhaRepositorio;
import br.edu.cesar.filafood.dominio.preparo.prazo.ItemRecebido;
import br.edu.cesar.filafood.dominio.preparo.prazo.RecebimentoNaCozinha;

/**
 * Serviço de aplicação do pedido com cupom (F10 RN 2 a RN 4 e RN 6) e da chegada à cozinha (F11 RN 3).
 *
 * <p>Cruza os contextos por id, como a {@code aplicacao/compras}: o preço vem do cardápio (F6), a
 * ficha técnica do estoque (F1), a configuração e o prazo da cozinha (F11) e a zona e a taxa da
 * entrega (F2). O envio é feito pela F4, que chama {@link #preparar} antes de gravar o pedido e
 * {@link #gravar} depois, na mesma transação: se algo for recusado, nada é gravado.
 */
public class PedidoComCupomServicoAplicacao {

    private final ProdutosDoCardapio produtos;
    private final FichaTecnicaRepositorio fichas;
    private final ConfiguracaoRepositorio configuracoes;
    private final ZonaDeEntregaRepositorio zonas;
    private final EscolhaDaZona escolhaDaZona;
    private final PoliticaDeTaxa politicaDeTaxa;
    private final CoordenadaDaRegiao coordenadas;
    private final AplicacaoDoCupom cupons;
    private final PedidoComCupomRepositorio pedidos;
    private final RecebimentoNaCozinha cozinha;
    private final PedidoNaCozinhaRepositorio pedidosNaCozinha;
    private final EntregaRepositorio entregas;
    private final Clock relogio;

    public PedidoComCupomServicoAplicacao(ProdutosDoCardapio produtos, FichaTecnicaRepositorio fichas,
            ConfiguracaoRepositorio configuracoes, ZonaDeEntregaRepositorio zonas, EscolhaDaZona escolhaDaZona,
            PoliticaDeTaxa politicaDeTaxa, CoordenadaDaRegiao coordenadas, AplicacaoDoCupom cupons,
            PedidoComCupomRepositorio pedidos, RecebimentoNaCozinha cozinha, PedidoNaCozinhaRepositorio pedidosNaCozinha,
            EntregaRepositorio entregas, Clock relogio) {
        this.produtos = produtos;
        this.fichas = fichas;
        this.configuracoes = configuracoes;
        this.zonas = zonas;
        this.escolhaDaZona = escolhaDaZona;
        this.politicaDeTaxa = politicaDeTaxa;
        this.coordenadas = coordenadas;
        this.cupons = cupons;
        this.pedidos = pedidos;
        this.cozinha = cozinha;
        this.pedidosNaCozinha = pedidosNaCozinha;
        this.entregas = entregas;
        this.relogio = relogio;
    }

    /**
     * Indicadores antes do envio: subtotal, desconto, valor do pedido, taxa estimada e total, com o
     * cupom aceito ou o motivo da recusa. Nada é gravado, e o cupom não é reservado.
     */
    @Transactional(readOnly = true)
    public ResumoDoPedido simular(RascunhoComCupom rascunho) {
        LocalDate hoje = LocalDate.now(relogio);
        Map<String, ProdutoParaVenda> catalogo = paraVenda(rascunho.unidadeId(), hoje);
        BigDecimal subtotal = rascunho.itens().stream().filter(item -> catalogo.containsKey(item.produtoId()))
                .filter(item -> item.quantidade() > 0)
                .map(item -> new ItemComPreco(item.produtoId(), "", item.quantidade(),
                        catalogo.get(item.produtoId()).precoVigente()).valor())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Optional<Cupom> cupom = Optional.empty();
        Optional<String> recusa = Optional.empty();
        if (rascunho.temCupom() && !rascunho.unidadeId().isBlank()) {
            try {
                cupom = Optional.of(cupons.conferir(rascunho.codigoDoCupom(), new PedidoParaCupom("", rascunho.clienteId(),
                        rascunho.unidadeId(), subtotal, pedidos.clienteTemPedidoAnterior(rascunho.clienteId(),
                                rascunho.pedidoId())), hoje));
            } catch (RegraDeNegocioException motivo) {
                recusa = Optional.of(motivo.getMessage());
            }
        }
        Endereco endereco = rascunho.modalidade() == Modalidade.ENTREGA
                ? localizar(rascunho.unidadeId(), rascunho.regiao()) : Endereco.NAO_LOCALIZADO;
        Optional<String> aviso = endereco.foraDasZonas() ? Optional.of("nenhuma zona atende o endereço")
                : Optional.empty();
        TotalDoPedido total = CalculoDoTotal.calcular(subtotal, cupom, rascunho.modalidade(), taxa(endereco.local()));
        return new ResumoDoPedido(total, cupom.map(Cupom::codigo), recusa, aviso, endereco.local().isPresent());
    }

    /**
     * Confere tudo o que a F10 e a F11 exigem para o pedido existir, sem gravar: a montagem com o
     * preço do momento (RN 2), o prazo prometido e as estações (F11 RN 3), o cupom (RN 3) e o total
     * (RN 4). A unidade e os produtos são os de destino, já escolhidos pela F4.
     */
    @Transactional(readOnly = true)
    public EnvioPreparado preparar(RascunhoComCupom rascunho) {
        Instant agora = relogio.instant();
        LocalDate hoje = LocalDate.now(relogio);
        Map<String, ProdutoParaVenda> catalogo = paraVenda(rascunho.unidadeId(), hoje);
        Endereco endereco = rascunho.modalidade() == Modalidade.ENTREGA
                ? localizar(rascunho.unidadeId(), rascunho.regiao()) : Endereco.NAO_LOCALIZADO;
        Optional<Localizacao> local = endereco.local();
        // Sem geocodificação, só a região com zona de mesmo nome tem coordenada. Região sem zona segue
        // o fluxo da F4 sem taxa estimada; a recusa da RN 2 é para o endereço localizado fora das zonas.
        PedidoMontado montado = MontagemDoPedido.montar(rascunho.unidadeId(), rascunho.clienteId(), rascunho.modalidade(),
                rascunho.itens(), catalogo, !endereco.foraDasZonas());
        PedidoNaCozinha naCozinha = cozinha.estimar(rascunho.pedidoId(), rascunho.unidadeId(),
                rascunho.modalidade() == Modalidade.RETIRADA ? Destino.RETIRADA : Destino.ENTREGA, agora,
                montado.itens().stream().map(item -> new ItemRecebido(item.produtoId(), item.nome(), item.quantidade()))
                        .toList());
        boolean anterior = pedidos.clienteTemPedidoAnterior(rascunho.clienteId(), rascunho.pedidoId());
        Optional<Cupom> cupom = rascunho.temCupom()
                ? Optional.of(cupons.conferir(rascunho.codigoDoCupom(), new PedidoParaCupom(rascunho.pedidoId(),
                        rascunho.clienteId(), rascunho.unidadeId(), montado.subtotal(), anterior), hoje))
                : Optional.empty();
        TotalDoPedido total = CalculoDoTotal.calcular(montado.subtotal(), cupom, rascunho.modalidade(), taxa(local));
        return new EnvioPreparado(rascunho.pedidoId(), montado, cupom.map(Cupom::codigo), total,
                local.map(Localizacao::coordenada), naCozinha, anterior, hoje, agora);
    }

    /** F8: a recompensa ocupa cozinha e estoque, mas não entra no subtotal nem no cupom. */
    @Transactional(readOnly = true)
    public EnvioPreparado comRecompensa(EnvioPreparado envio,
            OfertaDaRecompensa oferta) {
        var montado = envio.montado();
        var gratuito = MontagemDoPedido.montar(montado.unidadeId(), montado.clienteId(), montado.modalidade(),
                List.of(new ItemSolicitado(oferta.produtoId(), oferta.quantidade())),
                paraVenda(montado.unidadeId(), envio.hoje()), true);
        var itens = new java.util.ArrayList<ItemRecebido>();
        montado.itens().forEach(i -> itens.add(new ItemRecebido(i.produtoId(), i.nome(), i.quantidade())));
        gratuito.itens().forEach(i -> itens.add(new ItemRecebido(i.produtoId(), i.nome().substring(0, Math.min(107, i.nome().length())) + " (recompensa)", i.quantidade())));
        var naCozinha = cozinha.estimar(envio.pedidoId(), montado.unidadeId(),
                montado.modalidade() == Modalidade.RETIRADA ? Destino.RETIRADA : Destino.ENTREGA, envio.agora(), itens);
        return new EnvioPreparado(envio.pedidoId(), montado, envio.cupom(), envio.total(), envio.coordenada(),
                naCozinha, envio.clienteTemPedidoAnterior(), envio.hoje(), envio.agora());
    }

    /**
     * Grava o envio conferido, depois que a F4 gravou o pedido: o uso do cupom (conferido de novo sob
     * bloqueio), os valores e os preços, a coordenada da entrega e o pedido na fila de preparo.
     */
    @Transactional
    public void gravar(EnvioPreparado envio) {
        PedidoMontado montado = envio.montado();
        envio.cupom().ifPresent(codigo -> cupons.aplicar(codigo, new PedidoParaCupom(envio.pedidoId(), montado.clienteId(),
                montado.unidadeId(), montado.subtotal(), envio.clienteTemPedidoAnterior()), envio.hoje(), envio.agora()));
        Map<String, BigDecimal> precos = new LinkedHashMap<>();
        montado.itens().forEach(item -> precos.putIfAbsent(item.produtoId(), item.precoUnitario()));
        pedidos.registrarEnvio(envio.pedidoId(), montado.modalidade(), envio.total(), envio.cupom(), precos,
                envio.coordenada());
        pedidosNaCozinha.salvar(envio.naCozinha());
    }

    /** O cliente cancelou o pedido enviado (F4 RN 6): o uso do cupom é liberado (F10 RN 6). */
    @Transactional
    public void aoCancelarPeloCliente(String pedidoId) {
        cupons.liberar(pedidoId, relogio.instant());
    }

    /** Valores, cupom, histórico e prazo do pedido, com o total final quando a entrega já tem taxa. */
    @Transactional(readOnly = true)
    public Optional<DetalheDoPedido> detalhe(String pedidoId) {
        return pedidos.detalhe(pedidoId).map(detalhe -> detalhe.comTaxaDoDespacho(
                entregas.doPedido(pedidoId).map(Entrega::taxa).filter(taxa -> taxa != null)));
    }

    private Map<String, ProdutoParaVenda> paraVenda(String unidadeId, LocalDate hoje) {
        Map<String, ProdutoParaVenda> catalogo = new LinkedHashMap<>();
        if (unidadeId == null || unidadeId.isBlank()) {
            return catalogo;
        }
        for (Produto produto : produtos.daUnidade(unidadeId)) {
            String id = produto.id().toString();
            boolean comFicha = fichas.porProduto(unidadeId, ProdutoId.de(id)).filter(f -> f.quantidadeDeItens() > 0)
                    .isPresent();
            boolean comConfiguracao = configuracoes.doProduto(unidadeId, id).isPresent();
            catalogo.put(id, new ProdutoParaVenda(id, produto.nome(), produto.isAtivo(), comFicha, comConfiguracao,
                    produto.precoVigenteEm(hoje)));
        }
        return catalogo;
    }

    private Endereco localizar(String unidadeId, String regiao) {
        if (unidadeId == null || unidadeId.isBlank() || regiao == null || regiao.isBlank()) {
            return Endereco.NAO_LOCALIZADO;
        }
        return coordenadas.daRegiao(regiao).map(coordenada -> {
            List<ZonaDeEntrega> daUnidade = zonas.daUnidade(unidadeId);
            try {
                ZonaDeEntrega zona = escolhaDaZona.zonaDoEndereco(coordenada, daUnidade);
                return new Endereco(true, Optional.of(new Localizacao(zona, coordenada,
                        zona.centro().distanciaEmKm(coordenada))));
            } catch (br.edu.cesar.filafood.dominio.entrega.RegraDeNegocioException semZona) {
                return new Endereco(true, Optional.<Localizacao>empty());
            }
        }).orElse(Endereco.NAO_LOCALIZADO);
    }

    private TaxaEstimada taxa(Optional<Localizacao> local) {
        return valor -> local.map(l -> politicaDeTaxa.calcular(l.zona(), l.distanciaKm(), valor)).orElse(BigDecimal.ZERO);
    }

    private record Localizacao(ZonaDeEntrega zona, Coordenada coordenada, double distanciaKm) {
    }

    /** Endereço da entrega: localizado ou não e, se localizado, a zona da unidade que o atende. */
    private record Endereco(boolean localizado, Optional<Localizacao> local) {

        static final Endereco NAO_LOCALIZADO = new Endereco(false, Optional.empty());

        boolean foraDasZonas() {
            return localizado && local.isEmpty();
        }
    }
}
