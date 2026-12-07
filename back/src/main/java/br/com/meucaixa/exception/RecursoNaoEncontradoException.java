package br.com.meucaixa.exception;

/** O recurso pedido (cliente, conta, chave Pix, investimento) não existe. Vira HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
