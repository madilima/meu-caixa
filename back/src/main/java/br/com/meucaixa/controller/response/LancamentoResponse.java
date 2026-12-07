package br.com.meucaixa.controller.response;

import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.Natureza;
import br.com.meucaixa.domain.TipoLancamento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LancamentoResponse(
        Long id,
        Long contaId,
        String contaNumero,
        TipoLancamento tipo,
        Natureza natureza,
        BigDecimal valor,
        BigDecimal saldoApos,
        LocalDateTime dataHora,
        String descricao,
        Categoria categoria,
        String contraparte,
        String codigoOperacao
) {
}
