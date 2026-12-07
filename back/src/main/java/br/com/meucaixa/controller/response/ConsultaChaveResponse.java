package br.com.meucaixa.controller.response;

import br.com.meucaixa.domain.TipoChavePix;
import br.com.meucaixa.domain.TipoConta;

/** O que o app mostra antes de confirmar o Pix: para quem o dinheiro vai (com o CPF mascarado). */
public record ConsultaChaveResponse(
        String chave,
        TipoChavePix tipo,
        Long contaId,
        String titularNome,
        String titularCpf,
        String agencia,
        String numero,
        TipoConta contaTipo
) {
}
