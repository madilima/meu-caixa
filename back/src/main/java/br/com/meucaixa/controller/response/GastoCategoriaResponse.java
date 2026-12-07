package br.com.meucaixa.controller.response;

import br.com.meucaixa.domain.Categoria;

import java.math.BigDecimal;

/** percentual: fatia da categoria no total de gastos do mês (0 a 100). */
public record GastoCategoriaResponse(Categoria categoria, String nome, BigDecimal valor, BigDecimal percentual) {
}
