package br.com.meucaixa.repository;

import br.com.meucaixa.domain.Categoria;

import java.math.BigDecimal;

/** Linha do relatório de gastos, montada direto pela consulta (SELECT new ...). */
public record TotalPorCategoria(Categoria categoria, BigDecimal total) {
}
