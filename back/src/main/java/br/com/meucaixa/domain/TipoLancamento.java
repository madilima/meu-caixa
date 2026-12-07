package br.com.meucaixa.domain;

import lombok.Getter;

/** O que gerou o lançamento. Cada tipo já define se é entrada ou saída. */
@Getter
public enum TipoLancamento {

    DEPOSITO(Natureza.CREDITO),
    SAQUE(Natureza.DEBITO),
    PAGAMENTO(Natureza.DEBITO),
    TRANSFERENCIA_ENVIADA(Natureza.DEBITO),
    TRANSFERENCIA_RECEBIDA(Natureza.CREDITO),
    PIX_ENVIADO(Natureza.DEBITO),
    PIX_RECEBIDO(Natureza.CREDITO),
    APLICACAO(Natureza.DEBITO),
    RESGATE(Natureza.CREDITO);

    private final Natureza natureza;

    TipoLancamento(Natureza natureza) {
        this.natureza = natureza;
    }
}
