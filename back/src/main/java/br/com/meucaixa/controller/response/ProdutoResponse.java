package br.com.meucaixa.controller.response;

import br.com.meucaixa.domain.ProdutoInvestimento;

import java.math.BigDecimal;

public record ProdutoResponse(
        ProdutoInvestimento codigo,
        String nome,
        String descricao,
        BigDecimal taxaAnual,
        int carenciaDias,
        boolean isentoIr,
        BigDecimal valorMinimo
) {
}
