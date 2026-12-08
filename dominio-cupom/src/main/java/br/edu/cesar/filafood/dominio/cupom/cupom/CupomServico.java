package br.edu.cesar.filafood.dominio.cupom.cupom;

import java.util.List;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;

/** Serviço de domínio do cadastro de cupom (RN 1): código único na rede, edição e estado. */
public class CupomServico {

    private final CupomRepositorio repositorio;

    public CupomServico(CupomRepositorio repositorio) {
        if (repositorio == null) {
            throw new IllegalArgumentException("o repositório de cupons é obrigatório");
        }
        this.repositorio = repositorio;
    }

    public Cupom cadastrar(DadosDoCupom dados) {
        Cupom cupom = new Cupom(CupomId.novo(), dados);
        exigirCodigoLivre(cupom.codigo(), cupom.id());
        repositorio.salvar(cupom);
        return cupom;
    }

    /** A edição valida tudo antes de gravar; o código continua único, fora o do próprio cupom. */
    public Cupom editar(CupomId id, DadosDoCupom dados) {
        Cupom cupom = obter(id);
        Cupom conferido = new Cupom(id, dados);
        exigirCodigoLivre(conferido.codigo(), id);
        cupom.alterar(dados);
        repositorio.salvar(cupom);
        return cupom;
    }

    public Cupom desativar(CupomId id) {
        Cupom cupom = obter(id);
        cupom.desativar();
        repositorio.salvar(cupom);
        return cupom;
    }

    public Cupom reativar(CupomId id) {
        Cupom cupom = obter(id);
        cupom.reativar();
        repositorio.salvar(cupom);
        return cupom;
    }

    public Cupom obter(CupomId id) {
        return repositorio.porId(id).orElseThrow(() -> new RegraDeNegocioException("cupom não encontrado"));
    }

    public List<Cupom> listar() {
        return repositorio.todos();
    }

    private void exigirCodigoLivre(String codigo, CupomId dono) {
        repositorio.porCodigo(codigo).filter(existente -> !existente.id().equals(dono)).ifPresent(existente -> {
            throw new RegraDeNegocioException("já existe cupom com este código");
        });
    }
}
