package br.com.meucaixa.exception;

/**
 * A requisição está bem formada, mas uma regra do banco impede a operação
 * (ex.: saldo insuficiente, limite do Pix noturno). Vira HTTP 422.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
