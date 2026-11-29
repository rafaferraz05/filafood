package br.edu.cesar.filafood.dominio.fidelidade;

import java.time.Instant;
import java.util.Objects;

public record MovimentacaoDePontos(Tipo tipo, String origem, long pontos, Instant dataHora) {
    public enum Tipo { CREDITO_POR_ENTREGA, DEBITO_POR_RESGATE, DEVOLUCAO_DO_RESGATE }
    public MovimentacaoDePontos {
        Objects.requireNonNull(tipo);
        origem = Validacao.texto(origem, "informe a origem da movimentação");
        Validacao.exigir(pontos >= 0, "os pontos não podem ser negativos");
        Objects.requireNonNull(dataHora);
    }
}
