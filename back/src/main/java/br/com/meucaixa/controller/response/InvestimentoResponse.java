package br.com.meucaixa.controller.response;

import br.com.meucaixa.domain.ProdutoInvestimento;
import br.com.meucaixa.domain.StatusInvestimento;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Para um investimento ATIVO, rendimento, imposto e valor líquido são
 * calculados na hora ("se resgatasse hoje"). Para um RESGATADO, são os
 * valores registrados no resgate.
 */
public record InvestimentoResponse(
        Long id,
        Long contaId,
        String contaNumero,
        ProdutoInvestimento produto,
        String produtoNome,
        BigDecimal taxaAnual,
        BigDecimal valorAplicado,
        LocalDate dataAplicacao,
        LocalDate dataLiberacao,
        boolean liberado,
        StatusInvestimento status,
        long diasAplicados,
        BigDecimal rendimentoBruto,
        BigDecimal aliquotaIr,
        BigDecimal imposto,
        BigDecimal valorLiquido,
        LocalDate dataResgate
) {
}
