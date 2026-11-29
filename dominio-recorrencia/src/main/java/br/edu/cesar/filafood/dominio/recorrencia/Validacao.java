package br.edu.cesar.filafood.dominio.recorrencia;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class Validacao {
    private Validacao() {}
    static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new RegraDeRecorrenciaException(mensagem);
    }
    static String texto(String valor, String mensagem) {
        exigir(valor != null && !valor.isBlank(), mensagem);
        return valor.strip();
    }
    static BigDecimal dinheiro(BigDecimal valor, boolean positivo, String mensagem) {
        exigir(valor != null && (positivo ? valor.signum() > 0 : valor.signum() >= 0), mensagem);
        try { return valor.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException erro) { throw new RegraDeRecorrenciaException(mensagem); }
    }
}
