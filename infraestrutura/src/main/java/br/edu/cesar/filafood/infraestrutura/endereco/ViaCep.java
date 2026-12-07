package br.edu.cesar.filafood.infraestrutura.endereco;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import br.edu.cesar.filafood.aplicacao.atendimento.pedido.BairroPorCep;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
class ViaCep implements BairroPorCep {

    private static final Duration TEMPO_LIMITE = Duration.ofSeconds(3);

    private final URI base;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TEMPO_LIMITE).build();
    private final JsonMapper json = new JsonMapper();

    ViaCep(@Value("${filafood.cep.url:https://viacep.com.br/ws/}") URI base) {
        this.base = base;
    }

    @Override
    public Optional<String> buscar(String cep) {
        if (!cep.matches("[0-9]{8}")) {
            return Optional.empty();
        }
        HttpRequest consulta = HttpRequest.newBuilder(base.resolve(cep + "/json/"))
                .timeout(TEMPO_LIMITE).GET().build();
        try {
            HttpResponse<String> resposta = http.send(consulta, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 200) {
                return Optional.empty();
            }
            return Optional.of(json.readTree(resposta.body()).path("bairro").asString("").strip())
                    .filter(bairro -> !bairro.isEmpty());
        } catch (InterruptedException interrupcao) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (IOException | JacksonException falha) {
            return Optional.empty();
        }
    }
}
