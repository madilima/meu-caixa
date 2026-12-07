package br.com.meucaixa.domain;

import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Produtos oferecidos pelo banco. As taxas são fixas (simuladas) para o
 * projeto não depender de uma API de CDI/Selic.
 *
 *   Produto              | Taxa a.a. | Carência | IR         | Mínimo
 *   CDB Liquidez Diária  | 11,50%    | -        | regressivo | R$ 100
 *   Tesouro Selic        | 10,75%    | -        | regressivo | R$ 50
 *   LCI 90 dias          | 10,00%    | 90 dias  | isento     | R$ 1.000
 *   CDB Prefixado 1 ano  | 13,00%    | 365 dias | regressivo | R$ 500
 */
@Getter
public enum ProdutoInvestimento {

    CDB_LIQUIDEZ_DIARIA("CDB Liquidez Diária", "0.1150", 0, RegimeTributario.REGRESSIVO, "100.00",
            "Resgate a qualquer momento, rendendo todos os dias"),
    TESOURO_SELIC("Tesouro Selic", "0.1075", 0, RegimeTributario.REGRESSIVO, "50.00",
            "Título público, o investimento mais seguro do país"),
    LCI_90("LCI 90 dias", "0.1000", 90, RegimeTributario.ISENTO, "1000.00",
            "Isenta de Imposto de Renda, com carência de 90 dias"),
    CDB_PREFIXADO_1_ANO("CDB Prefixado 1 ano", "0.1300", 365, RegimeTributario.REGRESSIVO, "500.00",
            "Taxa maior para quem pode deixar o dinheiro parado por um ano");

    private final String nome;
    private final BigDecimal taxaAnual;
    private final int carenciaDias;
    private final RegimeTributario regime;
    private final BigDecimal valorMinimo;
    private final String descricao;

    ProdutoInvestimento(String nome, String taxaAnual, int carenciaDias, RegimeTributario regime,
                        String valorMinimo, String descricao) {
        this.nome = nome;
        this.taxaAnual = new BigDecimal(taxaAnual);
        this.carenciaDias = carenciaDias;
        this.regime = regime;
        this.valorMinimo = new BigDecimal(valorMinimo);
        this.descricao = descricao;
    }

    public boolean isIsentoIr() {
        return regime == RegimeTributario.ISENTO;
    }

    /**
     * Juros compostos por dia corrido: valor x ((1 + taxa anual) ^ (dias / 365) - 1).
     * A potência com expoente fracionário é feita em double e o resultado volta
     * para BigDecimal, arredondado em centavos.
     */
    public BigDecimal rendimentoBruto(BigDecimal valor, long dias) {
        double fator = Math.pow(1 + taxaAnual.doubleValue(), dias / 365.0) - 1;
        return valor.multiply(BigDecimal.valueOf(fator)).setScale(2, RoundingMode.HALF_EVEN);
    }

    public BigDecimal imposto(BigDecimal rendimento, long dias) {
        return rendimento.multiply(regime.aliquota(dias)).setScale(2, RoundingMode.HALF_EVEN);
    }

    public Simulacao simular(BigDecimal valor, long dias) {
        BigDecimal rendimento = rendimentoBruto(valor, dias);
        BigDecimal imposto = imposto(rendimento, dias);
        return new Simulacao(valor, dias, rendimento, regime.aliquota(dias), imposto,
                valor.add(rendimento).subtract(imposto));
    }
}
