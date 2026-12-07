package br.com.meucaixa.mapper;

import br.com.meucaixa.controller.response.ContaResponse;
import br.com.meucaixa.domain.Conta;

public final class ContaMapper {

    private ContaMapper() {
    }

    /** tipo, limite e saldoDisponivel vêm dos métodos polimórficos: não há instanceof aqui. */
    public static ContaResponse toResponse(Conta conta) {
        return new ContaResponse(
                conta.getId(),
                conta.getAgencia(),
                conta.getNumero(),
                conta.getTipo(),
                conta.getTitular().getId(),
                conta.getTitular().getNome(),
                conta.getSaldo(),
                conta.getLimite(),
                conta.saldoDisponivel(),
                conta.getStatus(),
                conta.getDataAbertura());
    }
}
