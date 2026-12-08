package br.edu.cesar.filafood.aplicacao.cupom;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Transactional;

import br.edu.cesar.filafood.aplicacao.atendimento.unidade.UnidadeRepositorioAplicacao;
import br.edu.cesar.filafood.dominio.atendimento.Unidade;
import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomId;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomServico;
import br.edu.cesar.filafood.dominio.cupom.cupom.DadosDoCupom;
import br.edu.cesar.filafood.dominio.cupom.uso.UsoDoCupomRepositorio;

/**
 * Serviço de aplicação da tela Cupons (F10 RN 1): listar, cadastrar, editar, desativar e reativar.
 * As unidades vêm do contexto de atendimento (F3), por id.
 */
public class CupomServicoAplicacao {

    private final CupomServico cupons;
    private final UsoDoCupomRepositorio usos;
    private final UnidadeRepositorioAplicacao unidades;
    private final Clock relogio;

    public CupomServicoAplicacao(CupomServico cupons, UsoDoCupomRepositorio usos, UnidadeRepositorioAplicacao unidades,
            Clock relogio) {
        this.cupons = cupons;
        this.usos = usos;
        this.unidades = unidades;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<CupomResumo> listar() {
        Map<String, String> nomes = nomesDasUnidades();
        LocalDate hoje = LocalDate.now(relogio);
        return cupons.listar().stream().sorted(Comparator.comparing(Cupom::codigo))
                .map(cupom -> resumo(cupom, nomes, hoje)).toList();
    }

    @Transactional(readOnly = true)
    public List<UnidadeDoCupom> unidades() {
        return unidades.listar().stream().map(unidade -> new UnidadeDoCupom(unidade.id(), unidade.nome()))
                .sorted(Comparator.comparing(UnidadeDoCupom::nome)).toList();
    }

    @Transactional(readOnly = true)
    public DadosDoCupom dados(String cupomId) {
        return cupons.obter(CupomId.de(cupomId)).dados();
    }

    @Transactional
    public CupomResumo cadastrar(DadosDoCupom dados) {
        return resumo(cupons.cadastrar(dados), nomesDasUnidades(), LocalDate.now(relogio));
    }

    @Transactional
    public CupomResumo editar(String cupomId, DadosDoCupom dados) {
        return resumo(cupons.editar(CupomId.de(cupomId), dados), nomesDasUnidades(), LocalDate.now(relogio));
    }

    @Transactional
    public CupomResumo desativar(String cupomId) {
        return resumo(cupons.desativar(CupomId.de(cupomId)), nomesDasUnidades(), LocalDate.now(relogio));
    }

    @Transactional
    public CupomResumo reativar(String cupomId) {
        return resumo(cupons.reativar(CupomId.de(cupomId)), nomesDasUnidades(), LocalDate.now(relogio));
    }

    private Map<String, String> nomesDasUnidades() {
        return unidades.listar().stream().collect(Collectors.toMap(Unidade::id, Unidade::nome, (a, b) -> a));
    }

    private CupomResumo resumo(Cupom cupom, Map<String, String> nomes, LocalDate hoje) {
        List<String> ondeVale = cupom.unidades().stream().map(id -> nomes.getOrDefault(id, id)).sorted().toList();
        return new CupomResumo(cupom.id().toString(), cupom.codigo(), cupom.tipo().rotulo(), cupom.valor(),
                cupom.descontoMaximo(), cupom.inicio(), cupom.fim(), cupom.valorMinimo(), usos.ativosDoCupom(cupom.id()),
                cupom.limiteTotal(), cupom.limitePorCliente(), ondeVale, cupom.somentePrimeiroPedido(),
                cupom.situacaoEm(hoje).rotulo());
    }
}
