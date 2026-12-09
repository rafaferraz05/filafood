package br.edu.cesar.filafood.dominio.compras;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Agregado OrdemDeCompra (F7 RN 5 e RN 6): a solicitação de insumos da unidade a um fornecedor, seus
 * itens, as transições de estado e os recebimentos.
 *
 * <p>Não depende do estoque: o insumo entra só pelo id e pelo estado (ativo ou não), que o caso de uso
 * lê da F1. O recebimento devolve o {@link RecebimentoDoItem} com o custo gravado na ordem, e é o caso
 * de uso que o leva à entrada por compra do estoque (F1 RN 3).
 */
public class OrdemDeCompra {

    /** Um item pedido na criação: o insumo, o estado dele no estoque e a quantidade. */
    public record ItemSolicitado(UUID insumoId, boolean insumoAtivo, BigDecimal quantidade) {
    }

    private final OrdemDeCompraId id;
    private final String unidadeId;
    private final FornecedorId fornecedorId;
    private EstadoDaOrdem estado;
    private final List<ItemDaOrdem> itens = new ArrayList<>();
    private final List<TransicaoDaOrdem> transicoes = new ArrayList<>();
    private final List<RecebimentoDoItem> recebimentos = new ArrayList<>();

    private OrdemDeCompra(OrdemDeCompraId id, String unidadeId, FornecedorId fornecedorId, EstadoDaOrdem estado) {
        this.id = id;
        this.unidadeId = unidadeId;
        this.fornecedorId = fornecedorId;
        this.estado = estado;
    }

    /**
     * Cria a ordem em rascunho (RN 5): unidade, fornecedor ativo e ao menos um item. O preço de cada item
     * é copiado do catálogo do fornecedor neste momento.
     */
    public static OrdemDeCompra criar(OrdemDeCompraId id, String unidadeId, Fornecedor fornecedor,
            List<ItemSolicitado> itens, Instant agora) {
        if (id == null) {
            throw new IllegalArgumentException("o id da ordem de compra é obrigatório");
        }
        if (unidadeId == null || unidadeId.isBlank()) {
            throw new RegraDeNegocioException("informe a unidade");
        }
        if (fornecedor == null) {
            throw new RegraDeNegocioException("informe o fornecedor");
        }
        if (!fornecedor.isAtivo()) {
            throw new RegraDeNegocioException("o fornecedor está inativo");
        }
        if (itens == null || itens.isEmpty()) {
            throw new RegraDeNegocioException("a ordem precisa de ao menos um item");
        }
        OrdemDeCompra ordem = new OrdemDeCompra(id, unidadeId, fornecedor.id(), EstadoDaOrdem.RASCUNHO);
        for (ItemSolicitado item : itens) {
            ordem.adicionar(fornecedor, item);
        }
        ordem.transicoes.add(new TransicaoDaOrdem(UUID.randomUUID(), EstadoDaOrdem.RASCUNHO, agora));
        return ordem;
    }

    /** Reconstitui a partir da persistência, sem repetir as validações. */
    public static OrdemDeCompra reconstituir(OrdemDeCompraId id, String unidadeId, FornecedorId fornecedorId,
            EstadoDaOrdem estado, List<ItemDaOrdem> itens, List<TransicaoDaOrdem> transicoes,
            List<RecebimentoDoItem> recebimentos) {
        OrdemDeCompra ordem = new OrdemDeCompra(id, unidadeId, fornecedorId, estado);
        ordem.itens.addAll(itens);
        ordem.transicoes.addAll(transicoes);
        ordem.recebimentos.addAll(recebimentos);
        return ordem;
    }

    /** Inclui um item enquanto a ordem está em rascunho, com o preço atual do catálogo. */
    public synchronized ItemDaOrdem incluirItem(Fornecedor fornecedor, ItemSolicitado item) {
        exigirRascunho();
        exigirMesmoFornecedor(fornecedor);
        return adicionar(fornecedor, item);
    }

    /** Altera a quantidade de um item em rascunho; o preço gravado não muda. */
    public synchronized void alterarQuantidade(Fornecedor fornecedor, UUID itemId, BigDecimal quantidade) {
        exigirRascunho();
        exigirMesmoFornecedor(fornecedor);
        ItemDaOrdem item = item(itemId);
        exigirMinimo(itemDoCatalogo(fornecedor, item.insumoId()), quantidade);
        item.alterarQuantidade(quantidade);
    }

    public synchronized void removerItem(UUID itemId) {
        exigirRascunho();
        ItemDaOrdem item = item(itemId);
        if (itens.size() == 1) {
            throw new RegraDeNegocioException("a ordem precisa de ao menos um item");
        }
        itens.remove(item);
    }

    /** Rascunho → enviada. */
    public synchronized void enviar(Instant agora) {
        if (estado != EstadoDaOrdem.RASCUNHO) {
            throw new RegraDeNegocioException("só a ordem em rascunho pode ser enviada");
        }
        mudarPara(EstadoDaOrdem.ENVIADA, agora);
    }

    /** Aceito em rascunho ou em ordem enviada sem recebimento. */
    public synchronized void cancelar(Instant agora) {
        if (!podeSerCancelada()) {
            throw new RegraDeNegocioException("a ordem só pode ser cancelada em rascunho ou enviada sem recebimento");
        }
        mudarPara(EstadoDaOrdem.CANCELADA, agora);
    }

    /**
     * Registra o recebimento de um item (RN 6): quantidade maior que zero, até o pendente, de insumo
     * ativo. Com todos os itens completos a ordem fica recebida; senão, recebida parcialmente.
     */
    public synchronized RecebimentoDoItem receber(UUID itemId, BigDecimal quantidade, boolean insumoAtivo,
            Instant agora) {
        if (estado == EstadoDaOrdem.RASCUNHO) {
            throw new RegraDeNegocioException("a ordem precisa ser enviada antes do recebimento");
        }
        if (estado == EstadoDaOrdem.RECEBIDA || estado == EstadoDaOrdem.CANCELADA) {
            throw new RegraDeNegocioException("a ordem recebida ou cancelada não pode ser alterada");
        }
        ItemDaOrdem item = item(itemId);
        if (quantidade == null || quantidade.signum() <= 0) {
            throw new RegraDeNegocioException("a quantidade recebida deve ser maior que zero");
        }
        if (quantidade.compareTo(item.pendente()) > 0) {
            throw new RegraDeNegocioException("a quantidade recebida ultrapassa a pendente do item");
        }
        if (!insumoAtivo) {
            throw new RegraDeNegocioException("o insumo está inativo");
        }
        item.registrarRecebimento(quantidade);
        RecebimentoDoItem recebimento = new RecebimentoDoItem(UUID.randomUUID(), item.id(), item.insumoId(),
                quantidade.setScale(3, RoundingMode.HALF_UP),
                item.precoUnitario(), agora);
        recebimentos.add(recebimento);
        EstadoDaOrdem proximo = itens.stream().allMatch(ItemDaOrdem::completo)
                ? EstadoDaOrdem.RECEBIDA
                : EstadoDaOrdem.RECEBIDA_PARCIALMENTE;
        if (proximo != estado) {
            mudarPara(proximo, agora);
        }
        return recebimento;
    }

    /** Quantidade do insumo ainda não recebida, se a ordem estiver aberta (RN 3). */
    public synchronized BigDecimal pendenteEmAberto(UUID insumoId) {
        if (!estado.aberta()) {
            return BigDecimal.ZERO;
        }
        return itens.stream()
                .filter(item -> item.insumoId().equals(insumoId))
                .map(ItemDaOrdem::pendente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public synchronized boolean podeSerAlterada() {
        return estado == EstadoDaOrdem.RASCUNHO;
    }

    public synchronized boolean podeSerCancelada() {
        return estado == EstadoDaOrdem.RASCUNHO || (estado == EstadoDaOrdem.ENVIADA && recebimentos.isEmpty());
    }

    public synchronized boolean podeReceber() {
        return estado.aberta();
    }

    public synchronized BigDecimal valorTotal() {
        return itens.stream().map(ItemDaOrdem::valor).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    public Optional<ItemDaOrdem> itemDoInsumo(UUID insumoId) {
        return itens.stream().filter(item -> item.insumoId().equals(insumoId)).findFirst();
    }

    private ItemDaOrdem adicionar(Fornecedor fornecedor, ItemSolicitado solicitado) {
        if (solicitado == null || solicitado.insumoId() == null) {
            throw new RegraDeNegocioException("informe o insumo");
        }
        if (!solicitado.insumoAtivo()) {
            throw new RegraDeNegocioException("o insumo está inativo");
        }
        ItemDoCatalogo doCatalogo = itemDoCatalogo(fornecedor, solicitado.insumoId());
        if (itemDoInsumo(solicitado.insumoId()).isPresent()) {
            throw new RegraDeNegocioException("o insumo já está na ordem");
        }
        exigirMinimo(doCatalogo, solicitado.quantidade());
        ItemDaOrdem item = new ItemDaOrdem(UUID.randomUUID(), solicitado.insumoId(), solicitado.quantidade(),
                doCatalogo.precoUnitario(), BigDecimal.ZERO);
        itens.add(item);
        return item;
    }

    private static ItemDoCatalogo itemDoCatalogo(Fornecedor fornecedor, UUID insumoId) {
        return fornecedor.itemDoInsumo(insumoId)
                .orElseThrow(() -> new RegraDeNegocioException("o insumo não está no catálogo do fornecedor"));
    }

    private static void exigirMinimo(ItemDoCatalogo doCatalogo, BigDecimal quantidade) {
        if (quantidade == null || quantidade.compareTo(doCatalogo.quantidadeMinima()) < 0) {
            throw new RegraDeNegocioException("a quantidade é menor que a mínima do catálogo");
        }
    }

    private void exigirRascunho() {
        if (estado != EstadoDaOrdem.RASCUNHO) {
            throw new RegraDeNegocioException("a ordem só pode ser alterada em rascunho");
        }
    }

    private void exigirMesmoFornecedor(Fornecedor fornecedor) {
        if (fornecedor == null || !fornecedor.id().equals(fornecedorId)) {
            throw new RegraDeNegocioException("o fornecedor não é o da ordem");
        }
    }

    private ItemDaOrdem item(UUID itemId) {
        return itens.stream().filter(item -> item.id().equals(itemId)).findFirst()
                .orElseThrow(() -> new RegraDeNegocioException("item da ordem não encontrado"));
    }

    private void mudarPara(EstadoDaOrdem novo, Instant agora) {
        estado = novo;
        transicoes.add(new TransicaoDaOrdem(UUID.randomUUID(), novo, agora));
    }

    public OrdemDeCompraId id() { return id; }
    public String unidadeId() { return unidadeId; }
    public FornecedorId fornecedorId() { return fornecedorId; }
    public synchronized EstadoDaOrdem estado() { return estado; }
    public synchronized List<ItemDaOrdem> itens() { return List.copyOf(itens); }
    public synchronized List<TransicaoDaOrdem> transicoes() { return List.copyOf(transicoes); }
    public synchronized List<RecebimentoDoItem> recebimentos() { return List.copyOf(recebimentos); }
}
