package br.edu.cesar.filafood.dominio.vendas;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** F13 RN 1 e RN 3: período do relatório, com as duas datas incluídas. */
public record Periodo(LocalDate inicio, LocalDate fim) {

    public static final int MAXIMO_DE_DIAS = 366;

    public static Periodo de(LocalDate inicio, LocalDate fim, LocalDate hoje) {
        if (inicio == null || fim == null) {
            throw new RegraDeNegocioException("informe as datas do período");
        }
        if (fim.isBefore(inicio)) {
            throw new RegraDeNegocioException("a data final deve ser maior ou igual à data inicial");
        }
        if (inicio.isAfter(hoje) || fim.isAfter(hoje)) {
            throw new RegraDeNegocioException("o período não pode ter datas futuras");
        }
        var periodo = new Periodo(inicio, fim);
        if (periodo.dias() > MAXIMO_DE_DIAS) {
            throw new RegraDeNegocioException("o período deve ter no máximo " + MAXIMO_DE_DIAS + " dias");
        }
        return periodo;
    }

    public long dias() {
        return ChronoUnit.DAYS.between(inicio, fim) + 1;
    }

    /** RN 3: mesma quantidade de dias, terminando no dia anterior ao início deste período. */
    public Periodo anterior() {
        var dias = dias();
        return new Periodo(inicio.minusDays(dias), inicio.minusDays(1));
    }
}
