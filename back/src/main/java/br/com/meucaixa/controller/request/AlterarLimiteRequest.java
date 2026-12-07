package br.com.meucaixa.controller.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AlterarLimiteRequest(

        @NotNull(message = "O limite é obrigatório")
        @DecimalMin(value = "0.00", message = "O limite não pode ser negativo")
        @DecimalMax(value = "10000.00", message = "O limite deve ser de no máximo R$ 10.000,00")
        @Digits(integer = 5, fraction = 2, message = "O limite deve ter no máximo 2 casas decimais")
        BigDecimal limite
) {
}
