package br.edu.cesar.filafood.parte2.mensageria;

import br.edu.cesar.filafood.parte2.persistencia.ItemDoPedido;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;

/**
 * Corpo da mensagem publicada na fila da região, em JSON (UTF-8):
 * <pre>{"id":"p-1","cliente":"Ana","regiao":"centro","itens":[{"insumo":"Pao","quantidade":1}]}</pre>
 * O {@code id} também vai em {@code messageId} nas propriedades, para a idempotência do
 * consumidor (tabela {@code mensagem_processada}, frente B).
 */
public record MensagemDoPedido(String id, String cliente, String regiao, List<ItemDoPedido> itens) {

    public static final String CONTENT_TYPE = "application/json";

    private static final ObjectMapper JSON = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public MensagemDoPedido {
        itens = List.copyOf(itens);
    }

    public byte[] paraBytes() {
        try {
            return JSON.writeValueAsBytes(this);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao serializar o pedido " + id, e);
        }
    }

    public static MensagemDoPedido deBytes(byte[] corpo) throws IOException {
        return JSON.readValue(corpo, MensagemDoPedido.class);
    }
}
