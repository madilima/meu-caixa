package br.com.meucaixa.exception;

/** O dado enviado conflita com um já existente (CPF, e-mail ou chave Pix repetidos). Vira HTTP 409. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
