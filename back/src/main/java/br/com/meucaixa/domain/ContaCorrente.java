package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Conta do dia a dia: paga contas e tem cheque especial (pode ficar negativa até o limite). */
@Entity
@DiscriminatorValue("CORRENTE")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ContaCorrente extends Conta {

    public static final BigDecimal LIMITE_MAXIMO = new BigDecimal("10000.00");

    @Column(name = "limite")
    private BigDecimal limite;

    public ContaCorrente(Cliente titular, long sequencial, BigDecimal limite, LocalDate hoje) {
        super(titular, sequencial, hoje);
        validarFaixa(limite);
        this.limite = limite;
    }

    @Override
    public TipoConta getTipo() {
        return TipoConta.CORRENTE;
    }

    @Override
    public BigDecimal getLimite() {
        return limite;
    }

    /**
     * O novo limite precisa cobrir o que já está sendo usado: com saldo de
     * -R$ 300, o limite não pode baixar para R$ 200.
     */
    @Override
    public void alterarLimite(BigDecimal novoLimite) {
        exigirAtiva();
        validarFaixa(novoLimite);
        BigDecimal emUso = getSaldo().signum() < 0 ? getSaldo().negate() : BigDecimal.ZERO;
        if (novoLimite.compareTo(emUso) < 0) {
            throw new RegraNegocioException(
                    "O limite não pode ser menor que o valor em uso no cheque especial (" + Reais.formatar(emUso) + ")");
        }
        this.limite = novoLimite;
    }

    public boolean isUsandoChequeEspecial() {
        return getSaldo().signum() < 0;
    }

    private static void validarFaixa(BigDecimal limite) {
        if (limite == null || limite.signum() < 0 || limite.compareTo(LIMITE_MAXIMO) > 0) {
            throw new RegraNegocioException("O limite deve estar entre R$ 0,00 e " + Reais.formatar(LIMITE_MAXIMO));
        }
    }
}
