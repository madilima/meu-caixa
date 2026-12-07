package br.com.meucaixa.domain;

/**
 * Resultado de uma transferência: o débito na origem e o crédito no destino,
 * com o mesmo código de operação. Não é uma tabela: os dois lançamentos já
 * guardam tudo, e o comprovante é montado a partir deles.
 */
public record Transferencia(MeioTransferencia meio, Lancamento debito, Lancamento credito) {

    public String codigo() {
        return debito.getCodigoOperacao();
    }
}
