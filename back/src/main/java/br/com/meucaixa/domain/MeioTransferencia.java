package br.com.meucaixa.domain;

import lombok.Getter;

/**
 * Pix (pela chave) ou transferência (por agência e número). Define os tipos
 * de lançamento gerados e o texto que aparece no extrato de cada lado.
 */
@Getter
public enum MeioTransferencia {

    PIX(TipoLancamento.PIX_ENVIADO, TipoLancamento.PIX_RECEBIDO, "Pix enviado", "Pix recebido"),
    TRANSFERENCIA(TipoLancamento.TRANSFERENCIA_ENVIADA, TipoLancamento.TRANSFERENCIA_RECEBIDA,
            "Transferência enviada", "Transferência recebida");

    private final TipoLancamento envio;
    private final TipoLancamento recebimento;
    private final String textoEnvio;
    private final String textoRecebimento;

    MeioTransferencia(TipoLancamento envio, TipoLancamento recebimento, String textoEnvio, String textoRecebimento) {
        this.envio = envio;
        this.recebimento = recebimento;
        this.textoEnvio = textoEnvio;
        this.textoRecebimento = textoRecebimento;
    }
}
