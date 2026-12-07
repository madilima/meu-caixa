package br.com.meucaixa.domain;

/** Resultado de uma aplicação: o investimento criado e o débito correspondente na conta. */
public record Aplicacao(Investimento investimento, Lancamento debito) {
}
