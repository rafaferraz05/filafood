package br.edu.cesar.filafood.aplicacao.cupom;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Linha da tela Cupons (F10 RN 1). A situação é a da lista: ativo, expirado ou desativado; os usos
 * são os ainda não liberados.
 */
public record CupomResumo(String id, String codigo, String tipo, BigDecimal valor, Optional<BigDecimal> descontoMaximo,
        LocalDate inicio, LocalDate fim, BigDecimal valorMinimo, long usos, int limiteTotal, int limitePorCliente,
        List<String> unidades, boolean somentePrimeiroPedido, String situacao) {

    public CupomResumo {
        unidades = List.copyOf(unidades);
    }

    public boolean ativo() {
        return !"desativado".equals(situacao);
    }
}
