package br.com.meucaixa.domain;

import java.math.BigDecimal;

/**
 * Como o Imposto de Renda incide sobre o rendimento. Estratégia implementada
 * por cada constante do enum.
 *
 *   REGRESSIVO (CDB, Tesouro): até 180 dias 22,5% · até 360 dias 20%
 *                              · até 720 dias 17,5% · acima de 720 dias 15%
 *   ISENTO (LCI): 0%
 */
public enum RegimeTributario {

    REGRESSIVO {
        @Override
        public BigDecimal aliquota(long dias) {
            if (dias <= 180) {
                return new BigDecimal("0.225");
            }
            if (dias <= 360) {
                return new BigDecimal("0.200");
            }
            if (dias <= 720) {
                return new BigDecimal("0.175");
            }
            return new BigDecimal("0.150");
        }
    },

    ISENTO {
        @Override
        public BigDecimal aliquota(long dias) {
            return BigDecimal.ZERO;
        }
    };

    public abstract BigDecimal aliquota(long dias);
}
