package br.edu.cesar.filafood.dominio.preparo.estacao;

import br.edu.cesar.filafood.dominio.preparo.RegraDeNegocioException;

/**
 * Estação de preparo da cozinha da unidade (RN 1), como chapa, fritadeira e montagem. Tem nome
 * único na unidade e capacidade, a quantidade de unidades de produto que prepara ao mesmo tempo.
 *
 * <p>Desativar não apaga a estação: ela deixa de receber produtos novos e pode ser reativada. A
 * recusa da desativação com itens na fila é do {@link EstacaoServico}, que consulta a fila.
 */
public class EstacaoDePreparo {

    private final EstacaoId id;
    private final String unidadeId;
    private String nome;
    private int capacidade;
    private boolean ativa = true;

    public EstacaoDePreparo(EstacaoId id, String unidadeId, String nome, int capacidade) {
        if (id == null) {
            throw new IllegalArgumentException("o id da estação é obrigatório");
        }
        if (unidadeId == null || unidadeId.isBlank()) {
            throw new RegraDeNegocioException("informe a unidade da estação");
        }
        this.id = id;
        this.unidadeId = unidadeId;
        alterar(nome, capacidade);
    }

    /** Reconstitui a estação a partir da persistência, preservando o estado. */
    public static EstacaoDePreparo reconstituir(EstacaoId id, String unidadeId, String nome, int capacidade,
            boolean ativa) {
        EstacaoDePreparo estacao = new EstacaoDePreparo(id, unidadeId, nome, capacidade);
        estacao.ativa = ativa;
        return estacao;
    }

    /** A edição valida os dois campos antes de alterar; prazos já gravados não mudam. */
    public final void alterar(String nome, int capacidade) {
        String nomeLimpo = nome == null ? "" : nome.strip().replaceAll("\\s+", " ");
        if (nomeLimpo.isEmpty()) {
            throw new RegraDeNegocioException("informe o nome da estação");
        }
        if (nomeLimpo.length() > 40) {
            throw new RegraDeNegocioException("o nome da estação deve ter até 40 caracteres");
        }
        if (capacidade <= 0) {
            throw new RegraDeNegocioException("a capacidade deve ser maior que zero");
        }
        this.nome = nomeLimpo;
        this.capacidade = capacidade;
    }

    void desativar() {
        if (!ativa) {
            throw new RegraDeNegocioException("a estação já está inativa");
        }
        ativa = false;
    }

    public void reativar() {
        if (ativa) {
            throw new RegraDeNegocioException("a estação já está ativa");
        }
        ativa = true;
    }

    /** Estação inativa não recebe produtos novos nem pedidos novos (RN 2 e RN 3). */
    public void exigirAtiva() {
        if (!ativa) {
            throw new RegraDeNegocioException("a estação " + nome + " está inativa");
        }
    }

    public EstacaoId id() {
        return id;
    }

    public String unidadeId() {
        return unidadeId;
    }

    public String nome() {
        return nome;
    }

    public int capacidade() {
        return capacidade;
    }

    public boolean isAtiva() {
        return ativa;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof EstacaoDePreparo estacao && id.equals(estacao.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
