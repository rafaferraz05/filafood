package br.edu.cesar.filafood.parte2.central;

import br.edu.cesar.filafood.parte2.mensageria.Topologia;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Roteia o pedido para a fila do restaurante que atende a região: {@code pedidos.<região>}.
 * A região é normalizada (sem acento, espaço nem caixa), então "Boa Viagem" e "boaviagem"
 * caem na mesma fila {@code pedidos.boaviagem}.
 */
public final class Roteador {

    private final Map<String, String> filaPorRegiao = new LinkedHashMap<>();

    public Roteador(List<String> regioesAtendidas) {
        for (String regiao : regioesAtendidas) {
            String normalizada = normalizar(regiao);
            if (!normalizada.isEmpty()) {
                filaPorRegiao.put(normalizada, Topologia.filaDaRegiao(normalizada));
            }
        }
        if (filaPorRegiao.isEmpty()) {
            throw new IllegalArgumentException("Configure ao menos uma região atendida.");
        }
    }

    public Optional<String> filaPara(String regiao) {
        return Optional.ofNullable(filaPorRegiao.get(normalizar(regiao)));
    }

    /** Filas de todas as regiões, para quem declara as filas no broker. */
    public List<String> filas() {
        return List.copyOf(filaPorRegiao.values());
    }

    static String normalizar(String regiao) {
        String semAcento = Normalizer.normalize(regiao, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
