package br.edu.cesar.filafood.dominio.cupom.uso;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import br.edu.cesar.filafood.dominio.cupom.RegraDeNegocioException;
import br.edu.cesar.filafood.dominio.cupom.cupom.Cupom;
import br.edu.cesar.filafood.dominio.cupom.cupom.CupomRepositorio;
import br.edu.cesar.filafood.dominio.cupom.validacao.ContextoDaValidacao;
import br.edu.cesar.filafood.dominio.cupom.validacao.ValidacaoDoCupom;

/**
 * Serviço de domínio do uso do cupom: confere o cupom pela RN 3, grava o uso ligado ao pedido e o
 * libera quando o pedido é recusado ou cancelado antes de concluído (RN 6).
 */
public class AplicacaoDoCupom {

    private final CupomRepositorio cupons;
    private final UsoDoCupomRepositorio usos;

    public AplicacaoDoCupom(CupomRepositorio cupons, UsoDoCupomRepositorio usos) {
        if (cupons == null || usos == null) {
            throw new IllegalArgumentException("os repositórios de cupom e de uso são obrigatórios");
        }
        this.cupons = cupons;
        this.usos = usos;
    }

    /** Confere o cupom sem gravar nada: é o botão "Aplicar cupom" antes do envio. */
    public Cupom conferir(String codigo, PedidoParaCupom pedido, LocalDate hoje) {
        Cupom cupom = cupons.porCodigo(codigoInformado(codigo))
                .orElseThrow(() -> new RegraDeNegocioException("cupom não encontrado"));
        validar(cupom, pedido, hoje);
        return cupom;
    }

    /**
     * Confere de novo, no envio, e grava o uso. O cupom é lido sob bloqueio para que dois pedidos não
     * usem a última vaga do limite ao mesmo tempo.
     */
    public UsoDoCupom aplicar(String codigo, PedidoParaCupom pedido, LocalDate hoje, Instant agora) {
        if (pedido.pedidoId() == null || pedido.pedidoId().isBlank()) {
            throw new IllegalArgumentException("o uso do cupom exige o pedido");
        }
        if (usos.porPedido(pedido.pedidoId()).isPresent()) {
            throw new RegraDeNegocioException("o pedido aceita no máximo um cupom");
        }
        Cupom cupom = cupons.porCodigoParaAplicar(codigoInformado(codigo))
                .orElseThrow(() -> new RegraDeNegocioException("cupom não encontrado"));
        validar(cupom, pedido, hoje);
        UsoDoCupom uso = new UsoDoCupom(UUID.randomUUID(), cupom.id(), pedido.pedidoId(), pedido.clienteId(), agora);
        usos.salvar(uso);
        return uso;
    }

    /** Libera o uso do pedido, se houver um ativo; pedido sem cupom não muda nada. */
    public Optional<UsoDoCupom> liberar(String pedidoId, Instant agora) {
        Optional<UsoDoCupom> uso = usos.porPedido(pedidoId).filter(UsoDoCupom::isAtivo);
        uso.ifPresent(ativo -> {
            ativo.liberar(agora);
            usos.salvar(ativo);
        });
        return uso;
    }

    private void validar(Cupom cupom, PedidoParaCupom pedido, LocalDate hoje) {
        ValidacaoDoCupom.validar(cupom, new ContextoDaValidacao(hoje, pedido.unidadeId(), pedido.subtotal(),
                usos.ativosDoCupom(cupom.id()), usos.ativosDoCliente(cupom.id(), pedido.clienteId()),
                pedido.clienteTemPedidoAnterior()));
    }

    private static String codigoInformado(String codigo) {
        String normalizado = Cupom.normalizarCodigo(codigo);
        if (normalizado.isEmpty()) {
            throw new RegraDeNegocioException("informe o código do cupom");
        }
        return normalizado;
    }
}
