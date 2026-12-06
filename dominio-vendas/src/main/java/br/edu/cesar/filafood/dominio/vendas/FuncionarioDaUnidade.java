package br.edu.cesar.filafood.dominio.vendas;

/** Fatos do funcionário que a F13 precisa. O cadastro dele é do contexto de atendimento. */
public record FuncionarioDaUnidade(String id, String unidadeId, Funcao funcao, boolean ativo) {

    boolean ehGestorAtivo() {
        return ativo && funcao == Funcao.GESTOR;
    }
}
