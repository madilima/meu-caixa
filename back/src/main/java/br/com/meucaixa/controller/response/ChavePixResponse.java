package br.com.meucaixa.controller.response;

import br.com.meucaixa.domain.TipoChavePix;
import br.com.meucaixa.domain.TipoConta;

import java.time.LocalDateTime;

public record ChavePixResponse(
        Long id,
        TipoChavePix tipo,
        String valor,
        Long contaId,
        String contaNumero,
        TipoConta contaTipo,
        LocalDateTime dataCriacao
) {
}
