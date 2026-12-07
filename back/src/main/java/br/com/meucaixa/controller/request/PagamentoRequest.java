package br.com.meucaixa.controller.request;

import br.com.meucaixa.domain.Categoria;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Exemplo: { "descricao": "Conta de luz", "valor": 189.90, "categoria": "CONTAS" } */
public record PagamentoRequest(

        @NotBlank(message = "A descrição é obrigatória")
        @Size(max = 100, message = "A descrição deve ter no máximo 100 caracteres")
        String descricao,

        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor deve ser maior que zero")
        @Digits(integer = 12, fraction = 2, message = "O valor deve ter no máximo 2 casas decimais")
        BigDecimal valor,

        @NotNull(message = "A categoria é obrigatória")
        Categoria categoria
) {
}
