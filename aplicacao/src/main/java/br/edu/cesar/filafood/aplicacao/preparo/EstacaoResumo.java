package br.edu.cesar.filafood.aplicacao.preparo;

/** Linha da tela Estações (F11 RN 1): cadastro e carga atual, em minutos pendentes. */
public record EstacaoResumo(String id, String nome, int capacidade, boolean ativa, int cargaMinutos,
        long itensPendentes) {
}
