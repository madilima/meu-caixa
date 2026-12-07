package br.com.meucaixa.controller.request;

import br.com.meucaixa.domain.TipoConta;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Exemplo: { "clienteId": 1, "tipo": "CORRENTE", "limite": 500 }
 * O limite só vale para a conta corrente (vazio = R$ 0,00).
 */
public record AbrirContaRequest(

        @NotNull(message = "O clienteId é obrigatório")
        Long clienteId,

        @NotNull(message = "O tipo da conta é obrigatório")
        TipoConta tipo,

        @DecimalMin(value = "0.00", message = "O limite não pode ser negativo")
        @DecimalMax(value = "10000.00", message = "O limite deve ser de no máximo R$ 10.000,00")
        @Digits(integer = 5, fraction = 2, message = "O limite deve ter no máximo 2 casas decimais")
        BigDecimal limite
) {
}
