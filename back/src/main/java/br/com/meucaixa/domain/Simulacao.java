package br.com.meucaixa.domain;

import java.math.BigDecimal;

/** Quanto um valor renderia num produto depois de alguns dias, já descontado o IR. */
public record Simulacao(
        BigDecimal valorAplicado,
        long dias,
        BigDecimal rendimentoBruto,
        BigDecimal aliquotaIr,
        BigDecimal imposto,
        BigDecimal valorLiquido
) {
}
