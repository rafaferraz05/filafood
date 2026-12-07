package br.edu.cesar.filafood.infraestrutura.endereco;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

class ViaCepTest {

    @Test
    void usaBairroDoEnderecoETrataCepSemBairro() throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/ws/51021010/json/", troca -> responder(troca,
                "{\"bairro\":\"Boa Viagem\",\"localidade\":\"Recife\",\"regiao\":\"Nordeste\"}"));
        servidor.createContext("/ws/99999999/json/", troca -> responder(troca, "{\"erro\":true}"));
        servidor.createContext("/ws/50000000/json/", troca -> responder(troca, "{\"bairro\":\"\",\"regiao\":\"Nordeste\"}"));
        servidor.start();
        try {
            ViaCep viaCep = new ViaCep(URI.create("http://127.0.0.1:" + servidor.getAddress().getPort() + "/ws/"));
            assertEquals(Optional.of("Boa Viagem"), viaCep.buscar("51021010"));
            assertEquals(Optional.empty(), viaCep.buscar("99999999"));
            assertEquals(Optional.empty(), viaCep.buscar("50000000"));
        } finally {
            servidor.stop(0);
        }
    }

    private static void responder(HttpExchange troca, String json) throws IOException {
        byte[] resposta = json.getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        troca.sendResponseHeaders(200, resposta.length);
        try (var corpo = troca.getResponseBody()) {
            corpo.write(resposta);
        }
    }
}
