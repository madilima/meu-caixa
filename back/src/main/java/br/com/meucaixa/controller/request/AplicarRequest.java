package br.com.meucaixa.controller.request;

import br.com.meucaixa.domain.ProdutoInvestimento;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** Exemplo: { "contaId": 1, "produto": "CDB_LIQUIDEZ_DIARIA", "valor": 1000 } */
public record AplicarRequest(

        @NotNull(message = "O contaId é obrigatório")
        Long contaId,

        @NotNull(message = "O produto é obrigatório")
        ProdutoInvestimento produto,

        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor deve ser maior que zero")
        @Digits(integer = 12, fraction = 2, message = "O valor deve ter no máximo 2 casas decimais")
        BigDecimal valor
) {
}
