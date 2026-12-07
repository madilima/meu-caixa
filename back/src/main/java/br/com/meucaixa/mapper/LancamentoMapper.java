package br.com.meucaixa.mapper;

import br.com.meucaixa.controller.response.ComprovanteResponse;
import br.com.meucaixa.controller.response.LancamentoResponse;
import br.com.meucaixa.domain.Lancamento;
import br.com.meucaixa.domain.Transferencia;

public final class LancamentoMapper {

    private LancamentoMapper() {
    }

    public static LancamentoResponse toResponse(Lancamento lancamento) {
        return new LancamentoResponse(
                lancamento.getId(),
                lancamento.getConta().getId(),
                lancamento.getConta().getNumero(),
                lancamento.getTipo(),
                lancamento.getNatureza(),
                lancamento.getValor(),
                lancamento.getSaldoApos(),
                lancamento.getDataHora(),
                lancamento.getDescricao(),
                lancamento.getCategoria(),
                lancamento.getContraparte(),
                lancamento.getCodigoOperacao());
    }

    public static ComprovanteResponse toComprovante(Transferencia transferencia) {
        Lancamento debito = transferencia.debito();
        Lancamento credito = transferencia.credito();
        return new ComprovanteResponse(
                transferencia.codigo(),
                transferencia.meio(),
                debito.getValor(),
                debito.getDataHora(),
                debito.getDescricao(),
                debito.getCategoria(),
                credito.getContraparte(),
                debito.getConta().agenciaENumero(),
                debito.getContraparte(),
                credito.getConta().agenciaENumero(),
                debito.getSaldoApos());
    }
}
