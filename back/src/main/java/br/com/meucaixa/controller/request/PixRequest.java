package br.com.meucaixa.controller.request;

import br.com.meucaixa.domain.Categoria;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Exemplo: { "contaOrigemId": 1, "chave": "bruno@email.com", "valor": 45.90, "categoria": "ALIMENTACAO" } */
public record PixRequest(

        @NotNull(message = "O contaOrigemId é obrigatório")
        Long contaOrigemId,

        @NotBlank(message = "A chave Pix é obrigatória")
        @Size(max = 77, message = "A chave Pix deve ter no máximo 77 caracteres")
        String chave,

        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor deve ser maior que zero")
        @Digits(integer = 12, fraction = 2, message = "O valor deve ter no máximo 2 casas decimais")
        BigDecimal valor,

        @Size(max = 60, message = "A descrição deve ter no máximo 60 caracteres")
        String descricao,

        Categoria categoria
) {
}
