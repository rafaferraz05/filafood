package br.edu.cesar.filafood.aplicacao.cardapio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.edu.cesar.filafood.aplicacao.estoque.produto.ProdutoResumo;
import br.edu.cesar.filafood.dominio.cardapio.Produto;
import br.edu.cesar.filafood.dominio.cardapio.ProdutoId;
import br.edu.cesar.filafood.dominio.cardapio.ProdutosDoCardapio;

class CardapioParaOEstoqueTest {

    private static final String UNIDADE = UUID.randomUUID().toString();
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 8);
    private static final Clock RELOGIO = Clock.fixed(HOJE.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneId.of("UTC"));

    @Test
    void entregaAFichaOsProdutosDaUnidadeComOMesmoIdEOPrecoVigente() {
        Produto burger = new Produto(ProdutoId.novo(), UNIDADE, "Burger Clássico", "Lanches", null,
                new BigDecimal("30.00"));
        burger.definirPreco(new BigDecimal("25.00"), HOJE.minusDays(1), HOJE.plusDays(1), HOJE.minusDays(1));
        Produto batata = Produto.reconstituir(ProdutoId.novo(), UNIDADE, "Batata Rústica", "Acompanhamentos",
                null, new BigDecimal("12.00"), false, List.of());
        Produto deOutraUnidade = new Produto(ProdutoId.novo(), UUID.randomUUID().toString(), "Suco", "Bebidas",
                null, new BigDecimal("8.00"));

        CardapioParaOEstoque catalogo = new CardapioParaOEstoque(
                new Cardapio(List.of(burger, batata, deOutraUnidade)), RELOGIO);

        assertEquals(List.of(
                new ProdutoResumo(burger.id().toString(), "Burger Clássico", new BigDecimal("25.00")),
                new ProdutoResumo(batata.id().toString(), "Batata Rústica", new BigDecimal("12.00"))),
                catalogo.daUnidade(UNIDADE));
    }

    private record Cardapio(List<Produto> produtos) implements ProdutosDoCardapio {
        @Override
        public Optional<Produto> porId(ProdutoId id) {
            return produtos.stream().filter(p -> p.id().equals(id)).findFirst();
        }

        @Override
        public Optional<Produto> porNome(String unidadeId, String nome) {
            return Optional.empty();
        }

        @Override
        public List<Produto> daUnidade(String unidadeId) {
            return produtos.stream().filter(p -> p.unidadeId().equals(unidadeId)).toList();
        }

        @Override
        public void salvar(Produto produto) {
        }

        @Override
        public void remover(ProdutoId id) {
        }
    }
}
