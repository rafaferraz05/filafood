package br.edu.cesar.filafood.dominio.fidelidade;

/** Raiz do catálogo. Produto ativo é informado pelo adaptador do cardápio. */
public final class Recompensa {
    public enum Estado { ATIVA, INATIVA, EXCLUIDA }

    private OfertaDaRecompensa oferta;
    private Estado estado = Estado.ATIVA;

    public synchronized EstadoPersistidoDaRecompensa estadoPersistido() {
        return new EstadoPersistidoDaRecompensa(oferta, estado);
    }
    /** Reconstituir não consulta o estado atual do produto nem reativa oferta excluída. */
    public static Recompensa reconstituir(EstadoPersistidoDaRecompensa s) {
        var o = s.oferta();
        var r = new Recompensa(o.recompensaId(), o.nome(), o.produtoId(), o.quantidade(), o.custoEmPontos(), true);
        r.estado = s.estado(); return r;
    }

    public Recompensa(String id, String nome, String produtoId, int quantidade,
            long custoEmPontos, boolean produtoAtivo) {
        Validacao.exigir(produtoAtivo, "o produto deve estar ativo");
        oferta = new OfertaDaRecompensa(id, nome, produtoId, quantidade, custoEmPontos);
    }

    public synchronized void editar(String nome, String produtoId, int quantidade,
            long custoEmPontos, boolean produtoAtivo) {
        exigirNaoExcluida();
        Validacao.exigir(produtoAtivo, "o produto deve estar ativo");
        // Constrói e valida antes de substituir: falhas não deixam edição parcial.
        OfertaDaRecompensa nova = new OfertaDaRecompensa(oferta.recompensaId(), nome,
                produtoId, quantidade, custoEmPontos);
        oferta = nova;
    }

    public synchronized void desativar() { exigirNaoExcluida(); estado = Estado.INATIVA; }
    public synchronized void reativar() { exigirNaoExcluida(); estado = Estado.ATIVA; }
    public synchronized void excluir() { estado = Estado.EXCLUIDA; }
    public synchronized Estado estado() { return estado; }
    public synchronized OfertaDaRecompensa oferta() { return oferta; }
    public synchronized boolean apareceNoCatalogo() { return estado != Estado.EXCLUIDA; }

    synchronized OfertaDaRecompensa paraNovoResgate() {
        Validacao.exigir(estado == Estado.ATIVA, "a recompensa não está ativa");
        return oferta;
    }

    private void exigirNaoExcluida() {
        Validacao.exigir(estado != Estado.EXCLUIDA, "a recompensa foi excluída");
    }
}
