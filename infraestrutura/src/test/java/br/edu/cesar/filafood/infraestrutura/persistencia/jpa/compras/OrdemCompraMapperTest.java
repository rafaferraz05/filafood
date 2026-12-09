package br.edu.cesar.filafood.infraestrutura.persistencia.jpa.compras;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.edu.cesar.filafood.dominio.compras.EstadoDaOrdem;
import br.edu.cesar.filafood.dominio.compras.Fornecedor;
import br.edu.cesar.filafood.dominio.compras.FornecedorId;
import br.edu.cesar.filafood.dominio.compras.ItemDaOrdem;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompra;
import br.edu.cesar.filafood.dominio.compras.OrdemDeCompraId;

class OrdemCompraMapperTest {

    private static final String UNIDADE = "00000000-0000-0000-0000-000000000001";
    private static final Instant T0 = Instant.parse("2026-12-08T10:00:00Z");

    private final UUID pao = UUID.randomUUID();
    private final UUID carne = UUID.randomUUID();

    @Test
    void idaEVoltaPreservaItensTransicoesERecebimentos() {
        OrdemDeCompra ordem = ordemEnviada();
        ItemDaOrdem itemPao = ordem.itemDoInsumo(pao).orElseThrow();
        ordem.receber(itemPao.id(), new BigDecimal("25"), true, T0.plusSeconds(120));

        OrdemDeCompra volta = OrdemCompraMapper.paraDominio(OrdemCompraMapper.paraJpa(ordem));

        assertEquals(ordem.id(), volta.id());
        assertEquals(UNIDADE, volta.unidadeId());
        assertEquals(EstadoDaOrdem.RECEBIDA_PARCIALMENTE, volta.estado());
        assertEquals(ordem.transicoes(), volta.transicoes());
        assertEquals(ordem.recebimentos(), volta.recebimentos());
        ItemDaOrdem paoDeVolta = volta.itemDoInsumo(pao).orElseThrow();
        assertEquals(0, new BigDecimal("15").compareTo(paoDeVolta.pendente()));
        assertEquals(0, new BigDecimal("0.45").compareTo(paoDeVolta.precoUnitario()));
    }

    @Test
    void atualizarAcrescentaHistoricoSemRecriarOQueJaEstaGravado() {
        OrdemDeCompra ordem = ordemEnviada();
        OrdemCompraJpa jpa = OrdemCompraMapper.paraJpa(ordem);
        OrdemCompraTransicaoJpa primeira = jpa.getTransicoes().get(0);
        ItemOrdemCompraJpa paoGerenciado = jpa.getItens().stream()
                .filter(i -> i.getInsumoId().equals(pao)).findFirst().orElseThrow();

        ordem.receber(ordem.itemDoInsumo(pao).orElseThrow().id(), new BigDecimal("40"), true, T0.plusSeconds(120));
        ordem.receber(ordem.itemDoInsumo(carne).orElseThrow().id(), new BigDecimal("10"), true, T0.plusSeconds(180));
        OrdemCompraMapper.atualizar(jpa, ordem);

        assertEquals("RECEBIDA", jpa.getEstado());
        assertSame(primeira, jpa.getTransicoes().get(0), "transição gravada não é recriada");
        assertEquals(4, jpa.getTransicoes().size());
        assertEquals(2, jpa.getRecebimentos().size());
        assertSame(paoGerenciado, jpa.getItens().stream()
                .filter(i -> i.getInsumoId().equals(pao)).findFirst().orElseThrow());
        assertEquals(0, new BigDecimal("40").compareTo(paoGerenciado.getQuantidadeRecebida()));
    }

    private OrdemDeCompra ordemEnviada() {
        Fornecedor fornecedor = new Fornecedor(FornecedorId.novo(), "Mercado Central", "11222333000181",
                "8133330002", "");
        fornecedor.incluirItem(pao, true, new BigDecimal("0.45"), new BigDecimal("20"), 4);
        fornecedor.incluirItem(carne, true, new BigDecimal("22.00"), new BigDecimal("5"), 2);
        OrdemDeCompra ordem = OrdemDeCompra.criar(OrdemDeCompraId.nova(), UNIDADE, fornecedor, List.of(
                new OrdemDeCompra.ItemSolicitado(pao, true, new BigDecimal("40")),
                new OrdemDeCompra.ItemSolicitado(carne, true, new BigDecimal("10"))), T0);
        ordem.enviar(T0.plusSeconds(60));
        return ordem;
    }
}
