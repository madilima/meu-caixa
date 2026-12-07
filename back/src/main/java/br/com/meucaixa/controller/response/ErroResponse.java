package br.com.meucaixa.controller.response;

/** Formato padrão de erro da API: { "mensagem": "Saldo insuficiente" } */
public record ErroResponse(String mensagem) {
}
