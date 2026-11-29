package br.edu.cesar.filafood.parte2.central;

import br.edu.cesar.filafood.parte2.central.ServicoDePedidos.Aceito;
import br.edu.cesar.filafood.parte2.central.ServicoDePedidos.Duplicado;
import br.edu.cesar.filafood.parte2.central.ServicoDePedidos.FalhaAoEnfileirar;
import br.edu.cesar.filafood.parte2.central.ServicoDePedidos.RegiaoNaoAtendida;
import br.edu.cesar.filafood.parte2.central.ServicoDePedidos.Resultado;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * API HTTP da central, com o servidor do próprio JDK e uma virtual thread por requisição.
 *
 * <ul>
 *   <li>{@code POST /pedidos}: 202 aceito, 200 duplicado, 400 inválido, 422 região não
 *       atendida, 503 broker indisponível.</li>
 *   <li>{@code POST /pedidos/{id}/cancelar}: 200 cancelado/repetido, 400 inválido, 404 ausente, 409 conflito.</li>
 *   <li>{@code GET /pedidos/{id}}: estado atual do pedido (200) ou 404.</li>
 *   <li>{@code GET /saude}: 200 se banco e broker respondem, 503 se não (healthcheck do compose).</li>
 * </ul>
 */
public final class ApiHttp implements AutoCloseable {

    private static final ObjectMapper JSON = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final HttpServer servidor;
    private final ServicoDePedidos servico;

    public ApiHttp(int porta, ServicoDePedidos servico) throws IOException {
        this.servico = servico;
        this.servidor = HttpServer.create(new InetSocketAddress(porta), 0);
        servidor.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        servidor.createContext("/pedidos", this::pedidos);
        servidor.createContext("/saude", this::saude);
    }

    public void iniciar() {
        servidor.start();
    }

    public int porta() {
        return servidor.getAddress().getPort();
    }

    @Override
    public void close() {
        servidor.stop(1);
    }

    private void pedidos(HttpExchange troca) throws IOException {
        try (troca) {
            try {
                String caminho = troca.getRequestURI().getRawPath();
                String metodo = troca.getRequestMethod();
                if (caminho.equals("/pedidos") || caminho.equals("/pedidos/")) {
                    if (metodo.equals("POST")) receber(troca);
                    else metodoNaoPermitido(troca, "POST");
                } else if (caminho.startsWith("/pedidos/")) {
                    String[] partes = caminho.substring("/pedidos/".length()).split("/", -1);
                    if (partes.length == 2 && partes[1].equals("cancelar")) {
                        if (metodo.equals("POST")) cancelar(troca, decodificarId(partes[0]));
                        else metodoNaoPermitido(troca, "POST");
                    } else if (partes.length == 1 && !partes[0].isEmpty()) {
                        if (metodo.equals("GET")) consultar(troca, decodificarId(partes[0]));
                        else metodoNaoPermitido(troca, "GET");
                    } else erro(troca, 404, "Rota não encontrada.");
                } else erro(troca, 404, "Rota não encontrada.");
            } catch (Exception e) {
                System.err.println("[central] erro inesperado: " + e);
                erro(troca, 500, "Erro interno na central.");
            }
        }
    }

    private static String decodificarId(String segmento) {
        // No path, '+' é literal; apenas os escapes percentuais são decodificados.
        return java.net.URLDecoder.decode(segmento.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    private static void metodoNaoPermitido(HttpExchange troca, String permitido) throws IOException {
        troca.getResponseHeaders().set("Allow", permitido);
        erro(troca, 405, "Use " + permitido + " nesta rota.");
    }

    private void cancelar(HttpExchange troca, String id) throws Exception {
        CancelamentoDoPedido comando;
        try (InputStream corpo = troca.getRequestBody()) {
            com.fasterxml.jackson.databind.JsonNode json = JSON.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(corpo);
            if (json == null || !json.isObject() || !json.hasNonNull("motivo") || !json.get("motivo").isTextual()) {
                erro(troca, 400, "Informe um objeto JSON com motivo textual."); return;
            }
            comando = new CancelamentoDoPedido(id, json.get("motivo").textValue());
        } catch (JsonProcessingException e) {
            erro(troca, 400, "JSON inválido."); return;
        } catch (IllegalArgumentException e) {
            erro(troca, 400, e.getMessage()); return;
        }
        var resultado = servico.cancelar(comando.id(), comando.motivo());
        switch (resultado.situacao()) {
            case CANCELADO, JA_CANCELADO -> responder(troca, 200, Map.of(
                    "id", resultado.id(), "estado", "CANCELADO",
                    "jaCancelado", resultado.situacao() == ServicoDePedidos.SituacaoDoCancelamento.JA_CANCELADO));
            case NAO_ENCONTRADO -> erro(troca, 404, "Pedido não encontrado.");
            case CONFLITO -> responder(troca, 409, Map.of("id", resultado.id(),
                    "estado", resultado.estado().name(), "erro", "Somente pedidos ENVIADO podem ser cancelados."));
        }
    }

    private void receber(HttpExchange troca) throws Exception {
        PedidoRecebido pedido;
        try (InputStream corpo = troca.getRequestBody()) {
            var json = JSON.readValue(corpo, ValidacaoDoPedido.PedidoJson.class);
            pedido = ValidacaoDoPedido.validar(json);
        } catch (JsonProcessingException e) {
            erro(troca, 400, "JSON inválido.");
            return;
        } catch (PedidoInvalido e) {
            erro(troca, 400, e.getMessage());
            return;
        }

        Resultado resultado;
        try {
            resultado = servico.receber(pedido);
        } catch (RegiaoNaoAtendida e) {
            erro(troca, 422, e.getMessage());
            return;
        } catch (FalhaAoEnfileirar e) {
            System.err.println("[central] " + pedido.id() + " não enfileirado: " + e.getCause());
            erro(troca, 503, e.getMessage());
            return;
        }

        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("id", resultado.id());
        switch (resultado) {
            case Aceito aceito -> {
                corpo.put("estado", "ENVIADO");
                corpo.put("fila", aceito.fila());
                System.out.println("[central] " + pedido.id() + " ENVIADO para " + aceito.fila());
                responder(troca, 202, corpo);
            }
            case Duplicado duplicado -> {
                corpo.put("estado", duplicado.estado().name());
                corpo.put("duplicado", true);
                System.out.println("[central] " + pedido.id() + " duplicado, ignorado");
                responder(troca, 200, corpo);
            }
        }
    }

    private void consultar(HttpExchange troca, String id) throws Exception {
        var estado = servico.consultar(id);
        if (estado.isEmpty()) {
            erro(troca, 404, "Pedido " + id + " não encontrado.");
            return;
        }
        responder(troca, 200, Map.of("id", id, "estado", estado.get().name()));
    }

    private void saude(HttpExchange troca) throws IOException {
        try (troca) {
            if (!servico.bancoDisponivel()) {
                responder(troca, 503, Map.of("status", "banco indisponível"));
            } else if (!servico.brokerDisponivel()) {
                responder(troca, 503, Map.of("status", "broker indisponível"));
            } else {
                responder(troca, 200, Map.of("status", "ok"));
            }
        }
    }

    private static void erro(HttpExchange troca, int status, String mensagem) throws IOException {
        responder(troca, status, Map.of("erro", mensagem));
    }

    private static void responder(HttpExchange troca, int status, Object corpo) throws IOException {
        byte[] bytes = JSON.writeValueAsString(corpo).getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        troca.sendResponseHeaders(status, bytes.length);
        troca.getResponseBody().write(bytes);
    }
}
