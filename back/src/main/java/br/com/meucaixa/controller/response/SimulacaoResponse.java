package br.com.meucaixa.controller.response;

import br.com.meucaixa.domain.ProdutoInvestimento;

import java.math.BigDecimal;

public record SimulacaoResponse(
        ProdutoInvestimento produto,
        BigDecimal valorAplicado,
        long dias,
        BigDecimal rendimentoBruto,
        BigDecimal aliquotaIr,
        BigDecimal imposto,
        BigDecimal valorLiquido
) {
}
