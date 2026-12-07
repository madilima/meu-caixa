package br.com.meucaixa.controller.request;

import br.com.meucaixa.domain.TipoChavePix;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Exemplo: { "contaId": 1, "tipo": "EMAIL", "valor": "ana@email.com" }
 * Para a chave ALEATORIA o valor é ignorado (o banco gera).
 */
public record CadastrarChaveRequest(

        @NotNull(message = "O contaId é obrigatório")
        Long contaId,

        @NotNull(message = "O tipo da chave é obrigatório")
        TipoChavePix tipo,

        @Size(max = 77, message = "A chave deve ter no máximo 77 caracteres")
        String valor
) {
}
