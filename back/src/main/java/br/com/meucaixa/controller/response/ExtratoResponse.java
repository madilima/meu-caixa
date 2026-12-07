package br.com.meucaixa.controller.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Extrato de uma conta entre duas datas (inclusive), do lançamento mais recente para o mais antigo. */
public record ExtratoResponse(
        ContaResponse conta,
        LocalDate inicio,
        LocalDate fim,
        BigDecimal totalEntradas,
        BigDecimal totalSaidas,
        List<LancamentoResponse> lancamentos
) {
}
