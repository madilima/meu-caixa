package br.com.meucaixa.controller.response;

import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.MeioTransferencia;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Comprovante de Pix ou transferência, montado a partir dos dois lançamentos gerados. */
public record ComprovanteResponse(
        String codigo,
        MeioTransferencia meio,
        BigDecimal valor,
        LocalDateTime dataHora,
        String descricao,
        Categoria categoria,
        String origemNome,
        String origemConta,
        String destinoNome,
        String destinoConta,
        BigDecimal saldoAposEnvio
) {
}
