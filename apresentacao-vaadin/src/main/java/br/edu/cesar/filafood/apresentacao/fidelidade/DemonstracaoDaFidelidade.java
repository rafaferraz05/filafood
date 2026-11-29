package br.edu.cesar.filafood.apresentacao.fidelidade;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** Identidade fixa local, enquanto o projeto não oferece autenticação de clientes. */
public final class DemonstracaoDaFidelidade {
    public static final String CLIENTE = "cliente-demonstracao-f8";
    private DemonstracaoDaFidelidade() { }
    public static boolean habilitada(Environment ambiente) {
        return ambiente.acceptsProfiles(Profiles.of("dev"));
    }
    public static void exigir(Environment ambiente) {
        if (!habilitada(ambiente)) throw new IllegalStateException("As telas de demonstração da F8 exigem o perfil dev.");
    }
}
