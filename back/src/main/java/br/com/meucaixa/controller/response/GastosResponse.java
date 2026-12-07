package br.com.meucaixa.controller.response;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/** Relatório de gastos de um mês, por categoria, comparado com o mês anterior. */
public record GastosResponse(
        YearMonth mes,
        BigDecimal total,
        BigDecimal totalMesAnterior,
        // Variação em % sobre o mês anterior; null quando o mês anterior não teve gastos.
        BigDecimal variacao,
        List<GastoCategoriaResponse> categorias,
        List<LancamentoResponse> maioresGastos
) {
}
