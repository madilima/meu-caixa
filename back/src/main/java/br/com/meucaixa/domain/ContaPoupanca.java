package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Conta para guardar dinheiro: nunca fica negativa (não tem limite) e não paga
 * contas. Recebe e envia Pix e transferências normalmente.
 */
@Entity
@DiscriminatorValue("POUPANCA")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ContaPoupanca extends Conta {

    public ContaPoupanca(Cliente titular, long sequencial, LocalDate hoje) {
        super(titular, sequencial, hoje);
    }

    @Override
    public TipoConta getTipo() {
        return TipoConta.POUPANCA;
    }

    @Override
    protected void validarPagamento() {
        throw new RegraNegocioException("A conta poupança não faz pagamentos. Use a conta corrente");
    }
}
