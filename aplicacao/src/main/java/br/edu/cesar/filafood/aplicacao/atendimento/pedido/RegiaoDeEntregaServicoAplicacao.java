package br.edu.cesar.filafood.aplicacao.atendimento.pedido;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.atendimento.Unidade;

@Service
public class RegiaoDeEntregaServicoAplicacao {

    private final UnidadeRepositorioAplicacao unidades;
    private final BairroPorCep bairros;

    public RegiaoDeEntregaServicoAplicacao(UnidadeRepositorioAplicacao unidades, BairroPorCep bairros) {
        this.unidades = unidades;
        this.bairros = bairros;
    }

    @Transactional(readOnly = true)
    public List<String> regioesCadastradas() {
        return unidades.listar().stream()
                .flatMap(unidade -> Stream.concat(Stream.of(unidade.regiao()), unidade.regioesAdicionais().stream()))
                .distinct().toList();
    }

    /** Retirada presencial considera apenas a região principal de cada unidade disponível. */
    @Transactional(readOnly = true)
    public List<String> regioesDeRetirada() {
        return unidades.listar().stream().filter(Unidade::disponivel)
                .map(Unidade::regiao).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    public Optional<String> peloEndereco(String endereco, List<String> regioes) {
        // Reconhece um bairro escrito como parte separada do endereço, sem confundi-lo com o logradouro.
        List<String> partes = Arrays.stream(endereco.split("[,;\\n]|\\s+[-–—]\\s+"))
                .skip(1).map(RegiaoDeEntregaServicoAplicacao::normalizar).toList();
        return unicaCorrespondencia(partes, regioes);
    }

    public Optional<String> peloCep(String cep, List<String> regioes) {
        String texto = cep.strip();
        if (!texto.matches("[0-9]{5}-?[0-9]{3}")) {
            throw new RegraDeNegocioException("informe um CEP com 8 algarismos");
        }
        return bairros.buscar(texto.replace("-", ""))
                .map(bairro -> unicaCorrespondencia(List.of(normalizar(bairro)), regioes).orElse(bairro));
    }

    private static Optional<String> unicaCorrespondencia(List<String> partes, List<String> regioes) {
        List<String> correspondencias = regioes.stream()
                .filter(regiao -> partes.contains(normalizar(regiao)))
                .toList();
        if (correspondencias.isEmpty()) {
            return Optional.empty();
        }
        String primeira = correspondencias.getFirst();
        return correspondencias.stream().allMatch(primeira::equalsIgnoreCase)
                ? Optional.of(primeira) : Optional.empty();
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
