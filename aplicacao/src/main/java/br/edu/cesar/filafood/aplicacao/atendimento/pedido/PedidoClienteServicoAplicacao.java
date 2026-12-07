package br.edu.cesar.filafood.aplicacao.atendimento.pedido;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.EstadoDoPedido;
import br.edu.cesar.filafood.dominio.atendimento.ItemDoPedido;
import br.edu.cesar.filafood.dominio.atendimento.Pedido;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.atendimento.Unidade;
import br.edu.cesar.filafood.dominio.cardapio.Produto;
import br.edu.cesar.filafood.dominio.cardapio.ProdutoId;
import br.edu.cesar.filafood.dominio.cardapio.ProdutosDoCardapio;

@Service
public class PedidoClienteServicoAplicacao {

    private static final String UNIDADE_UNICA = "Escolha apenas uma unidade para concluir seu pedido.";

    private final PedidoDoClienteRepositorio pedidos;
    private final UnidadeRepositorioAplicacao unidades;
    private final ProdutosDoCardapio produtos;

    public PedidoClienteServicoAplicacao(PedidoDoClienteRepositorio pedidos, UnidadeRepositorioAplicacao unidades,
            ProdutosDoCardapio produtos) {
        this.pedidos = pedidos;
        this.unidades = unidades;
        this.produtos = produtos;
    }

    @Transactional(readOnly = true)
    public List<CatalogoParaPedido> catalogos(String regiao, List<ItemDoPedido> itens) {
        if (itens.isEmpty()) {
            if (regiao.isBlank()) {
                return List.of();
            }
            return unidades.listar().stream().filter(unidade -> unidade.atende(regiao))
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
                .map(unidade -> unidade.atende(regiao)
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
        unidades.porId(UUID.fromString(origem)).filter(unidade -> unidade.atende(rascunho.regiao()))
                .orElseThrow(() -> new RegraDeNegocioException("a unidade deste produto não está disponível para a região de entrega"));
        rascunho.adicionar(produtoId, quantidade);
    }

    @Transactional(readOnly = true)
    public Map<String, String> nomesDosItens(List<ItemDoPedido> itens) {
        Map<String, String> nomes = new LinkedHashMap<>();
        produtosDoRascunho(itens).forEach((id, produto) -> nomes.put(id, produto.nome()));
        return nomes;
    }

    @Transactional
    public UUID enviar(UUID clienteId, Pedido rascunho) {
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
        List<ItemDoPedido> itensDoRascunho = rascunho.itens();
        Map<String, Produto> originais = exigirProdutosDoRascunho(itensDoRascunho);
        String origem = exigirUnidadeUnica(originais);
        List<Unidade> disponiveis = unidades.disponiveisParaEnvio(pedido.regiao());
        List<CatalogoDaUnidade> compativeis = disponiveis.stream().map(this::catalogoDaUnidade)
                .filter(catalogo -> catalogo.fornece(originais))
                .toList();
        Optional<CatalogoDaUnidade> destino = compativeis.stream()
                .min(Comparator.comparing((CatalogoDaUnidade catalogo) -> !catalogo.unidade().id().equals(origem))
                        .thenComparing(CatalogoDaUnidade::unidade, prioridadeDaRegiao(pedido.regiao())));

        Map<String, Produto> catalogo = new LinkedHashMap<>();
        for (ItemDoPedido item : itensDoRascunho) {
            Produto original = originais.get(item.produto());
            Produto produto = destino.map(unidade -> unidade.equivalente(original).orElseThrow()).orElse(original);
            String produtoId = produto.id().toString();
            catalogo.put(produtoId, produto);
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
        List<PedidoDoCliente.Item> itens = pedido.itens().stream()
                .map(item -> new PedidoDoCliente.Item(item.produto(), catalogo.get(item.produto()).nome(), item.quantidade()))
                .toList();
        pedidos.registrar(pedido, total, itens);
        return UUID.fromString(pedido.id());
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
