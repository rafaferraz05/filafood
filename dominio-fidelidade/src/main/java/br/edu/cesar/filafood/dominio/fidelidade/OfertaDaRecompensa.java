package br.edu.cesar.filafood.dominio.fidelidade;

/** Composição imutável: o resgate conserva a oferta confirmada. */
public record OfertaDaRecompensa(String recompensaId, String nome, String produtoId,
        int quantidade, long custoEmPontos) {
    public OfertaDaRecompensa {
        recompensaId = Validacao.texto(recompensaId, "informe o identificador da recompensa");
        nome = Validacao.texto(nome, "informe o nome da recompensa");
        produtoId = Validacao.texto(produtoId, "informe o produto da recompensa");
        Validacao.exigir(quantidade > 0, "a quantidade deve ser maior que zero");
        Validacao.exigir(custoEmPontos > 0, "o custo em pontos deve ser maior que zero");
    }
}
