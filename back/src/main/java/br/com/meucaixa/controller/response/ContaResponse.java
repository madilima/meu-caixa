package br.com.meucaixa.controller.response;

import br.com.meucaixa.domain.StatusConta;
import br.com.meucaixa.domain.TipoConta;

import java.math.BigDecimal;
import java.time.LocalDate;

/** saldoDisponivel = saldo + limite (quanto ainda pode sair da conta). */
public record ContaResponse(
        Long id,
        String agencia,
        String numero,
        TipoConta tipo,
        Long titularId,
        String titularNome,
        BigDecimal saldo,
        BigDecimal limite,
        BigDecimal saldoDisponivel,
        StatusConta status,
        LocalDate dataAbertura
) {
}
