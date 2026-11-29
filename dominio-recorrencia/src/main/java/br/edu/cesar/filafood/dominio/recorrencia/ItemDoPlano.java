package br.edu.cesar.filafood.dominio.recorrencia;

public record ItemDoPlano(String produtoId, int quantidade) {
    public ItemDoPlano {
        produtoId = Validacao.texto(produtoId, "informe o produto do plano");
        Validacao.exigir(quantidade > 0, "a quantidade deve ser maior que zero");
    }
}
