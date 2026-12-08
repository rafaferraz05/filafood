package br.edu.cesar.filafood.dominio.cupom.cupom;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Dados do cadastro de cupom (RN 1), como o gestor os informa no formulário. A validação é do
 * {@link Cupom}; este registro só agrupa os campos para o cadastro e a edição.
 *
 * @param descontoMaximo teto opcional do desconto; {@code null} quando o cupom não tem teto
 */
public record DadosDoCupom(String codigo, TipoDeCupom tipo, BigDecimal valor, LocalDate inicio, LocalDate fim,
        BigDecimal valorMinimo, int limiteTotal, int limitePorCliente, Set<String> unidades,
        BigDecimal descontoMaximo, boolean somentePrimeiroPedido) {

    public DadosDoCupom {
        unidades = unidades == null ? Set.of() : Set.copyOf(unidades);
    }
}
