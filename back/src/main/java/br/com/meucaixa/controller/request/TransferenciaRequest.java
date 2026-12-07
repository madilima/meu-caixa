package br.com.meucaixa.controller.request;

import br.com.meucaixa.domain.Categoria;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Transferência por agência e número.
 * Exemplo: { "contaOrigemId": 1, "agencia": "0001", "numero": "100003-0", "valor": 50, "categoria": "LAZER" }
 * A categoria é opcional (padrão OUTROS) e é ignorada entre contas do mesmo titular.
 */
public record TransferenciaRequest(

        @NotNull(message = "O contaOrigemId é obrigatório")
        Long contaOrigemId,

        @NotBlank(message = "A agência é obrigatória")
        @Pattern(regexp = "\\d{4}", message = "A agência deve ter 4 dígitos")
        String agencia,

        @NotBlank(message = "O número da conta é obrigatório")
        @Pattern(regexp = "\\d{6}-\\d", message = "O número da conta deve estar no formato 000000-0")
        String numero,

        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor deve ser maior que zero")
        @Digits(integer = 12, fraction = 2, message = "O valor deve ter no máximo 2 casas decimais")
        BigDecimal valor,

        @Size(max = 60, message = "A descrição deve ter no máximo 60 caracteres")
        String descricao,

        Categoria categoria
) {
}
