package br.edu.cesar.filafood.aplicacao.compras;

import java.util.List;

/** Comando de criação da ordem de compra em rascunho (F7 RN 5). */
public record NovaOrdemDeCompra(String unidadeId, String fornecedorId, List<ItemParaOrdem> itens) {
}
