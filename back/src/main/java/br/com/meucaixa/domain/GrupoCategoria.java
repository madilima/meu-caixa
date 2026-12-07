package br.com.meucaixa.domain;

/**
 * DESPESA e RECEITA entram nos relatórios de gastos e no fluxo mensal.
 * INTERNA é dinheiro que só muda de lugar (entre contas do mesmo titular ou
 * para investimentos): não é gasto nem ganho, então fica fora dos gráficos.
 */
public enum GrupoCategoria {
    DESPESA,
    RECEITA,
    INTERNA
}
