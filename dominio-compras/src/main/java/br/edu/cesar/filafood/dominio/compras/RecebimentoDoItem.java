package br.edu.cesar.filafood.dominio.compras;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Recebimento registrado de um item da ordem (F7 RN 6). É imutável: depois de registrado não pode ser
 * alterado nem excluído. O custo unitário é o preço gravado na ordem; é ele que vai para a entrada por
 * compra do estoque (F1 RN 3).
 */
public record RecebimentoDoItem(UUID id, UUID itemId, UUID insumoId, BigDecimal quantidade,
        BigDecimal custoUnitario, Instant registradoEm) {
}
