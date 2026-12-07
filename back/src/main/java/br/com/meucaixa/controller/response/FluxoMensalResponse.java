package br.com.meucaixa.controller.response;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Receitas x despesas de um mês. Movimentações internas (entre contas, investimentos) ficam de fora. */
public record FluxoMensalResponse(YearMonth mes, BigDecimal entradas, BigDecimal saidas, BigDecimal resultado) {
}
