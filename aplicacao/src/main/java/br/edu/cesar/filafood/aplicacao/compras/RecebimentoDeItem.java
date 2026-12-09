package br.edu.cesar.filafood.aplicacao.compras;

import java.math.BigDecimal;
import java.util.UUID;

/** Comando de recebimento de um item da ordem (F7 RN 6). */
public record RecebimentoDeItem(String ordemId, UUID itemId, BigDecimal quantidade) {
}
