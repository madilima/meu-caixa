package br.com.meucaixa.controller.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Exemplo: { "valor": 150.00, "descricao": "Salário" } (descrição opcional). */
public record DepositoRequest(

        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor deve ser maior que zero")
        @Digits(integer = 12, fraction = 2, message = "O valor deve ter no máximo 2 casas decimais")
        BigDecimal valor,

        @Size(max = 100, message = "A descrição deve ter no máximo 100 caracteres")
        String descricao
) {
}
