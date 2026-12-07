package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Limites de segurança do Pix, inspirados nas regras do Banco Central:
 *
 *   - até 5 chaves por conta;
 *   - das 20h às 6h, no máximo R$ 1.000,00 por Pix;
 *   - no máximo R$ 5.000,00 enviados por dia, por conta.
 *
 * Os limites não valem entre contas do mesmo titular.
 */
public final class RegrasPix {

    public static final int LIMITE_CHAVES_POR_CONTA = 5;
    public static final BigDecimal LIMITE_NOTURNO = new BigDecimal("1000.00");
    public static final BigDecimal LIMITE_DIARIO = new BigDecimal("5000.00");
    public static final LocalTime INICIO_NOTURNO = LocalTime.of(20, 0);
    public static final LocalTime FIM_NOTURNO = LocalTime.of(6, 0);

    private RegrasPix() {
    }

    public static boolean isHorarioNoturno(LocalTime hora) {
        return !hora.isBefore(INICIO_NOTURNO) || hora.isBefore(FIM_NOTURNO);
    }

    public static void validarNovaChave(int chavesDaConta) {
        if (chavesDaConta >= LIMITE_CHAVES_POR_CONTA) {
            throw new RegraNegocioException(
                    "A conta já tem " + LIMITE_CHAVES_POR_CONTA + " chaves Pix, que é o limite permitido");
        }
    }

    /**
     * @param enviadoHoje total de Pix já enviados hoje pela conta de origem para outras pessoas
     */
    public static void validarEnvio(Conta origem, Conta destino, BigDecimal valor,
                                    BigDecimal enviadoHoje, LocalDateTime agora) {
        if (origem.mesmoTitular(destino)) {
            return;
        }
        if (isHorarioNoturno(agora.toLocalTime()) && valor.compareTo(LIMITE_NOTURNO) > 0) {
            throw new RegraNegocioException(
                    "Das 20h às 6h o limite é de " + Reais.formatar(LIMITE_NOTURNO) + " por Pix");
        }
        BigDecimal restante = LIMITE_DIARIO.subtract(enviadoHoje);
        if (valor.compareTo(restante) > 0) {
            throw new RegraNegocioException("Limite diário de Pix excedido. Você ainda pode enviar "
                    + Reais.formatar(restante.max(BigDecimal.ZERO)) + " hoje");
        }
    }
}
