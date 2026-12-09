package br.edu.cesar.filafood.aplicacao.atendimento.pedido;

import br.edu.cesar.filafood.dominio.fidelidade.OfertaDaRecompensa;

import br.edu.cesar.filafood.dominio.fidelidade.ContaDeFidelidade.MotivoDaLiberacao;

import br.edu.cesar.filafood.aplicacao.fidelidade.FidelidadeDoPedidoServicoAplicacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeRepositorioAplicacao;
import br.edu.cesar.filafood.aplicacao.cupom.DetalheDoPedido;
import br.edu.cesar.filafood.aplicacao.cupom.EnvioPreparado;
import br.edu.cesar.filafood.aplicacao.cupom.PedidoComCupomServicoAplicacao;
import br.edu.cesar.filafood.aplicacao.cupom.RascunhoComCupom;
import br.edu.cesar.filafood.aplicacao.cupom.ResumoDoPedido;
import br.edu.cesar.filafood.aplicacao.retirada.RetiradaServicoAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.atendimento.ItemDoPedido;
import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.atendimento.Unidade;
import br.edu.cesar.filafood.dominio.cardapio.Produto;
import br.edu.cesar.filafood.dominio.cardapio.ProdutoId;
import br.edu.cesar.filafood.dominio.cardapio.ProdutosDoCardapio;
import br.edu.cesar.filafood.dominio.cupom.pedido.ItemSolicitado;
import br.edu.cesar.filafood.dominio.cupom.pedido.Modalidade;

@Service
public class PedidoClienteServicoAplicacao {

    private static final String UNIDADE_UNICA = "Escolha apenas uma unidade para concluir seu pedido.";

    private final PedidoDoClienteRepositorio pedidos;
    private final UnidadeRepositorioAplicacao unidades;
    private final ProdutosDoCardapio produtos;
    /** F10 e F11: cupom, valores e prazo do pedido. Ausente, o envio é o da F4 sem eles. */
    private final PedidoComCupomServicoAplicacao comCupom;
    /** F14: pedido de retirada enviado recebe a senha do dia. Ausente, nenhuma senha é emitida. */
    private final RetiradaServicoAplicacao retiradas;
    private final FidelidadeDoPedidoServicoAplicacao fidelidade;

    public PedidoClienteServicoAplicacao(PedidoDoClienteRepositorio pedidos, UnidadeRepositorioAplicacao unidades,
            ProdutosDoCardapio produtos) {
        this(pedidos, unidades, produtos, null, null);
    }

    public PedidoClienteServicoAplicacao(PedidoDoClienteRepositorio pedidos, UnidadeRepositorioAplicacao unidades,
            ProdutosDoCardapio produtos, PedidoComCupomServicoAplicacao comCupom) {
        this(pedidos, unidades, produtos, comCupom, null);
    }

    public PedidoClienteServicoAplicacao(PedidoDoClienteRepositorio pedidos, UnidadeRepositorioAplicacao unidades,
            ProdutosDoCardapio produtos, PedidoComCupomServicoAplicacao comCupom,
            RetiradaServicoAplicacao retiradas) {
        this(pedidos, unidades, produtos, comCupom, retiradas, null);
    }

    @Autowired
    public PedidoClienteServicoAplicacao(PedidoDoClienteRepositorio pedidos, UnidadeRepositorioAplicacao unidades,
            ProdutosDoCardapio produtos, PedidoComCupomServicoAplicacao comCupom, RetiradaServicoAplicacao retiradas,
            FidelidadeDoPedidoServicoAplicacao fidelidade) {
        this.fidelidade = fidelidade;
        this.pedidos = pedidos;
        this.unidades = unidades;
        this.produtos = produtos;
        this.comCupom = comCupom;
        this.retiradas = retiradas;
    }

    @Transactional(readOnly = true)
    public List<CatalogoParaPedido> catalogos(String regiao, List<ItemDoPedido> itens) {
        return catalogos(regiao, itens, false);
    }

    @Transactional(readOnly = true)
    public List<CatalogoParaPedido> catalogos(String regiao, List<ItemDoPedido> itens, boolean retirada) {
        if (itens.isEmpty()) {
            if (regiao.isBlank()) {
                return List.of();
            }
            return unidades.listar().stream().filter(unidade -> atendeModalidade(unidade, regiao, retirada))
                    .sorted(prioridadeDaRegiao(regiao.strip()))
                    .map(this::catalogoDaUnidade)
                    .filter(catalogo -> !catalogo.produtos().isEmpty())
                    .map(CatalogoDaUnidade::opcao)
                    .toList();
        }
        Map<String, Produto> originais = produtosDoRascunho(itens);
        List<String> origens = origensDosProdutos(originais);
        if (originais.size() != itens.size() || origens.size() != 1) {
            return List.of();
        }
        return unidades.porId(UUID.fromString(origens.getFirst()))
                .filter(unidade -> !retirada || unidade.regiao().equalsIgnoreCase(regiao.strip()))
                .map(unidade -> atendeModalidade(unidade, regiao, retirada)
                        ? catalogoDaUnidade(unidade).opcao()
                        : new CatalogoParaPedido(unidade.id(), unidade.nome(), List.of()))
                .stream().toList();
    }

    @Transactional(readOnly = true)
    public void adicionar(Pedido rascunho, String produtoId, int quantidade) {
        Map<String, Produto> composicao = exigirProdutosDoRascunho(rascunho.itens());
        Produto produto = produtos.porId(ProdutoId.de(produtoId)).filter(Produto::isAtivo)
                .orElseThrow(() -> new RegraDeNegocioException("este produto não está mais no cardápio"));
        composicao.put(produtoId, produto);
        String origem = exigirUnidadeUnica(composicao);
        unidades.porId(UUID.fromString(origem))
                .filter(unidade -> atendeModalidade(unidade, rascunho.regiao(), rascunho.retirada()))
                .orElseThrow(() -> new RegraDeNegocioException(rascunho.retirada()
                        ? "a unidade deste produto não está disponível na região da retirada"
                        : "a unidade deste produto não está disponível para a região de entrega"));
        rascunho.adicionar(produtoId, quantidade);
    }

    @Transactional(readOnly = true)
    public Map<String, String> nomesDosItens(List<ItemDoPedido> itens) {
        Map<String, String> nomes = new LinkedHashMap<>();
        produtosDoRascunho(itens).forEach((id, produto) -> nomes.put(id, produto.nome()));
        return nomes;
    }

    /**
     * Indicadores do rascunho para a tela (F10 RN 3 e RN 4): valores, taxa estimada e o cupom aceito ou
     * recusado, na unidade escolhida. Nada é gravado.
     */
    @Transactional(readOnly = true)
    public Optional<ResumoDoPedido> simular(UUID clienteId, Pedido rascunho, String unidadeId, String codigoDoCupom) {
        if (comCupom == null || unidadeId == null || unidadeId.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(traduzir(() -> comCupom.simular(comCupom(clienteId.toString(), rascunho, unidadeId,
                rascunho.itens(), codigoDoCupom))));
    }

    @Transactional
    public UUID enviar(UUID clienteId, Pedido rascunho) {
        return enviar(clienteId, rascunho, "");
    }

    /** Envio com o cupom informado; código vazio é envio sem cupom (F10 RN 3). */
    @Transactional
    public UUID enviar(UUID clienteId, Pedido rascunho, String codigoDoCupom) {
        return enviar(clienteId, rascunho, codigoDoCupom, null);
    }

    /** Um resgate opcional do próprio cliente; toda recusa desfaz envio e vínculo. */
    @Transactional
    public UUID enviar(UUID clienteId, Pedido rascunho, String codigoDoCupom, String resgateId) {
        return enviarComAutorizacao(clienteId, rascunho, codigoDoCupom, resgateId, precos -> true).orElseThrow();
    }

    /** F9: a decisão recebe os preços efetivos antes de qualquer gravação do pedido.
     * A aplicação chamadora deve participar da mesma transação e nunca expor o predicado na UI. */
    @Transactional
    public Optional<UUID> enviarRecorrente(UUID clienteId, Pedido rascunho,
            java.util.function.Predicate<Map<String, BigDecimal>> autorizar) {
        return enviarRecorrente(clienteId, rascunho, null, autorizar);
    }

    @Transactional
    public Optional<UUID> enviarRecorrente(UUID clienteId, Pedido rascunho, String resgateId,
            java.util.function.Predicate<Map<String, BigDecimal>> autorizar) {
        return enviarComAutorizacao(clienteId, rascunho, "", resgateId, autorizar);
    }

    private Optional<UUID> enviarComAutorizacao(UUID clienteId, Pedido rascunho, String codigoDoCupom,
            String resgateId, java.util.function.Predicate<Map<String, BigDecimal>> autorizar) {
        if (!clienteId.toString().equals(rascunho.clienteId())) {
            throw new RegraDeNegocioException("pedido não encontrado para este cliente");
        }
        rascunho.validarParaEnvio();
        if (rascunho.endereco().length() > 255) {
            throw new RegraDeNegocioException("o endereço de entrega deve ter até 255 caracteres");
        }

        // O rascunho da sessão continua editável se a transação do envio falhar.
        Pedido pedido = new Pedido(rascunho.id(), rascunho.clienteId());
        pedido.editarDados(rascunho.nomeCliente(), rascunho.endereco(), rascunho.regiao());
        pedido.escolherRetirada(rascunho.retirada());
        List<ItemDoPedido> itensDoRascunho = rascunho.itens();
        Map<String, Produto> originais = exigirProdutosDoRascunho(itensDoRascunho);
        String origem = exigirUnidadeUnica(originais);
        List<Unidade> disponiveis = unidades.disponiveisParaEnvio(pedido.regiao());
        if (pedido.retirada()) {
            // A unidade física escolhida não pode ser trocada sem o consentimento do cliente.
            disponiveis = disponiveis.stream()
                    .filter(unidade -> unidade.id().equals(origem))
                    .filter(unidade -> atendeModalidade(unidade, pedido.regiao(), true)).toList();
            if (disponiveis.isEmpty()) {
                throw new RegraDeNegocioException("a unidade escolhida para retirada não está disponível nesta região; revise o pedido");
            }
        }
        List<CatalogoDaUnidade> compativeis = disponiveis.stream().map(this::catalogoDaUnidade)
                .filter(catalogo -> catalogo.fornece(originais))
                .toList();
        Optional<CatalogoDaUnidade> destino = compativeis.stream()
                .min(Comparator.comparing((CatalogoDaUnidade catalogo) -> !catalogo.unidade().id().equals(origem))
                        .thenComparing(CatalogoDaUnidade::unidade, prioridadeDaRegiao(pedido.regiao())));

        if (pedido.retirada() && destino.isEmpty()) {
            throw new RegraDeNegocioException("a unidade escolhida não dispõe de todos os produtos para retirada; revise o pedido");
        }

        Map<String, Produto> catalogo = new LinkedHashMap<>();
        Map<String, String> produtosEfetivos = new LinkedHashMap<>();
        for (ItemDoPedido item : itensDoRascunho) {
            Produto original = originais.get(item.produto());
            Produto produto = destino.map(unidade -> unidade.equivalente(original).orElseThrow()).orElse(original);
            String produtoId = produto.id().toString();
            catalogo.put(produtoId, produto);
            produtosEfetivos.put(item.produto(), produtoId);
            pedido.adicionar(produtoId, item.quantidade());
        }
        if (disponiveis.isEmpty()) {
            pedido.enviar(List.of());
        } else {
            pedido.enviar(destino.map(CatalogoDaUnidade::unidade).stream().toList(),
                    "nenhuma unidade disponível da região fornece todos os produtos do pedido");
        }

        LocalDate hoje = LocalDate.now();
        BigDecimal total = pedido.itens().stream()
                .map(item -> catalogo.get(item.produto()).precoVigenteEm(hoje)
                        .multiply(BigDecimal.valueOf(item.quantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new RegraDeNegocioException("valor do pedido acima do limite");
        }
        // F10 e F11: confere montagem, prazo, cupom e total antes de gravar; recusado, nada é gravado.
        Optional<EnvioPreparado> preparado = comCupom == null || pedido.estado() != EstadoDoPedido.ENVIADO
                ? Optional.empty()
                : Optional.of(traduzir(() -> comCupom.preparar(comCupom(clienteId.toString(), pedido,
                        pedido.unidadeId(), pedido.itens(), codigoDoCupom))));
        Map<String, BigDecimal> precosEfetivos = new LinkedHashMap<>();
        for (int i = 0; i < itensDoRascunho.size(); i++) {
            String original = itensDoRascunho.get(i).produto();
            String efetivo = produtosEfetivos.get(original);
            BigDecimal preco = preparado.isPresent()
                    ? preparado.orElseThrow().montado().itens().stream()
                        .filter(item -> item.produtoId().equals(efetivo)).findFirst().orElseThrow().precoUnitario()
                    : catalogo.get(efetivo).precoVigenteEm(hoje);
            precosEfetivos.put(original, preco);
        }
        if (!autorizar.test(Map.copyOf(precosEfetivos))) return Optional.empty();
        if (resgateId != null && !resgateId.isBlank() && (fidelidade == null || preparado.isEmpty()))
            throw new RegraDeNegocioException("não é possível aplicar recompensa neste pedido");
        var recompensa = fidelidade == null ? Optional.<OfertaDaRecompensa>empty()
                : traduzir(() -> fidelidade.preparar(clienteId.toString(), resgateId, pedido.unidadeId()));
        if (recompensa.isPresent()) {
            var envio = preparado.orElseThrow();
            preparado = Optional.of(traduzir(() -> comCupom.comRecompensa(envio, recompensa.orElseThrow())));
        }
        BigDecimal valor = preparado.map(envio -> envio.total().valorDoPedido()).orElse(total);
        List<PedidoDoCliente.Item> itens = pedido.itens().stream()
                .map(item -> new PedidoDoCliente.Item(item.produto(), catalogo.get(item.produto()).nome(), item.quantidade()))
                .toList();
        pedidos.registrar(pedido, valor, itens);
        preparado.ifPresent(envio -> traduzir(() -> {
            comCupom.gravar(envio);
            return envio;
        }));
        recompensa.ifPresent(oferta -> traduzir(() -> {
            fidelidade.vincular(clienteId.toString(), resgateId, pedido.id(), oferta);
            return oferta;
        }));
        if (retiradas != null && pedido.retirada() && pedido.estado() == EstadoDoPedido.ENVIADO) {
            traduzir(() -> {
                retiradas.pedidoEnviado(pedido.id(), pedido.unidadeId(), true);
                return pedido;
            });
        }
        return Optional.of(UUID.fromString(pedido.id()));
    }

    /** Valores, cupom, prazo prometido e histórico do pedido do cliente (F10 RN 4 e RN 5, F11 RN 3). */
    @Transactional(readOnly = true)
    public Optional<DetalheDoPedido> valores(UUID clienteId, UUID pedidoId) {
        if (comCupom == null) {
            return Optional.empty();
        }
        return comCupom.detalhe(pedidoId.toString()).filter(detalhe -> clienteId.toString().equals(detalhe.clienteId()));
    }

    @Transactional(readOnly = true)
    public List<PedidoDoCliente> historico(UUID clienteId) {
        return pedidos.historico(clienteId);
    }

    @Transactional(readOnly = true)
    public PedidoDoCliente obter(UUID clienteId, UUID pedidoId) {
        return pedidos.porId(clienteId, pedidoId)
                .orElseThrow(() -> new RegraDeNegocioException("pedido não encontrado para este cliente"));
    }

    @Transactional
    public void cancelar(UUID clienteId, UUID pedidoId) {
        EstadoDoPedido estado = pedidos.estadoParaAlterar(clienteId, pedidoId)
                .orElseThrow(() -> new RegraDeNegocioException("pedido não encontrado para este cliente"));
        Pedido.validarCancelamentoPeloCliente(estado);
        pedidos.marcarCancelado(pedidoId);
        if (comCupom != null) {
            comCupom.aoCancelarPeloCliente(pedidoId.toString());
        }
        if (fidelidade != null) fidelidade.liberar(pedidoId.toString(),
                MotivoDaLiberacao.PEDIDO_CANCELADO);
    }

    private static RascunhoComCupom comCupom(String clienteId, Pedido pedido, String unidadeId, List<ItemDoPedido> itens,
            String codigoDoCupom) {
        return new RascunhoComCupom(pedido.id(), clienteId, unidadeId,
                pedido.retirada() ? Modalidade.RETIRADA : Modalidade.ENTREGA, pedido.regiao(),
                itens.stream().map(item -> new ItemSolicitado(item.produto(), item.quantidade())).toList(),
                codigoDoCupom);
    }

    /** As regras da F10, da F11 e da F14 chegam com a mensagem delas; a tela da F4 mostra a recusa da F4. */
    private static <T> T traduzir(Supplier<T> acao) {
        try {
            return acao.get();
        } catch (br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException
                | br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException
                | br.edu.cesar.filafood.dominio.retirada.RegraDeNegocioException
                | br.edu.cesar.filafood.dominio.fidelidade.RegraDeNegocioException recusa) {
            throw new RegraDeNegocioException(recusa.getMessage());
        }
    }

    private Map<String, Produto> produtosDoRascunho(List<ItemDoPedido> itens) {
        Map<String, Produto> encontrados = new LinkedHashMap<>();
        for (ItemDoPedido item : itens) {
            produtos.porId(ProdutoId.de(item.produto()))
                    .ifPresent(produto -> encontrados.put(item.produto(), produto));
        }
        return encontrados;
    }

    private Map<String, Produto> exigirProdutosDoRascunho(List<ItemDoPedido> itens) {
        Map<String, Produto> encontrados = produtosDoRascunho(itens);
        if (encontrados.size() != itens.size()) {
            throw new RegraDeNegocioException("um dos produtos do rascunho não está mais no cardápio");
        }
        return encontrados;
    }

    private static List<String> origensDosProdutos(Map<String, Produto> produtos) {
        return produtos.values().stream().map(Produto::unidadeId).distinct().limit(2).toList();
    }

    private static String exigirUnidadeUnica(Map<String, Produto> produtos) {
        List<String> origens = origensDosProdutos(produtos);
        if (origens.size() != 1) {
            throw new RegraDeNegocioException(UNIDADE_UNICA);
        }
        return origens.getFirst();
    }

    private CatalogoDaUnidade catalogoDaUnidade(Unidade unidade) {
        return new CatalogoDaUnidade(unidade, produtos.daUnidade(unidade.id()).stream().filter(Produto::isAtivo).toList());
    }

    private static boolean atendeModalidade(Unidade unidade, String regiao, boolean retirada) {
        return unidade.atende(regiao)
                && (!retirada || unidade.regiao().equalsIgnoreCase(regiao.strip()));
    }

    private static Comparator<Unidade> prioridadeDaRegiao(String regiao) {
        return Comparator.comparing(unidade -> !unidade.regiao().equalsIgnoreCase(regiao));
    }

    private record CatalogoDaUnidade(Unidade unidade, List<Produto> produtos) {
        CatalogoParaPedido opcao() {
            List<ProdutoParaPedido> opcoes = produtos.stream()
                    .map(produto -> new ProdutoParaPedido(produto.id().toString(), produto.nome(), unidade.nome()))
                    .toList();
            return new CatalogoParaPedido(unidade.id(), unidade.nome(), opcoes);
        }

        boolean fornece(Map<String, Produto> originais) {
            return originais.values().stream().allMatch(original -> equivalente(original).isPresent());
        }

        Optional<Produto> equivalente(Produto original) {
            if (unidade.id().equals(original.unidadeId())) {
                return produtos.stream().filter(produto -> produto.id().equals(original.id())).findFirst();
            }
            // O cardápio identifica produtos por unidade. Só troca por um equivalente ativo inequívoco.
            List<Produto> equivalentes = produtos.stream()
                    .filter(produto -> produto.nome().equalsIgnoreCase(original.nome())
                            && produto.categoria().equalsIgnoreCase(original.categoria()))
                    .limit(2).toList();
            return equivalentes.size() == 1 ? Optional.of(equivalentes.getFirst()) : Optional.empty();
        }
    }
}
