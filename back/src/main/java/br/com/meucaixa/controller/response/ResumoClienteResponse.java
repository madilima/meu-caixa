package br.com.meucaixa.controller.response;

import java.math.BigDecimal;
import java.util.List;

/** Tudo o que o painel do cliente mostra, numa chamada só. */
public record ResumoClienteResponse(
        ClienteResponse cliente,
        List<ContaResponse> contas,
        // Soma dos saldos das contas ativas (pode ser negativo com cheque especial).
        BigDecimal saldoEmContas,
        // Valor líquido dos investimentos ativos, se resgatados hoje.
        BigDecimal investido,
        BigDecimal patrimonio,
        FluxoMensalResponse mesAtual,
        List<FluxoMensalResponse> fluxoMensal,
        List<GastoCategoriaResponse> gastosDoMes,
        List<LancamentoResponse> ultimosLancamentos
) {
}
