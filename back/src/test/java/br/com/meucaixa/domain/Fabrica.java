package br.com.meucaixa.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Objetos prontos para os testes de domínio, com datas fixas. */
final class Fabrica {

    static final LocalDate HOJE = LocalDate.of(2026, 11, 10);
    static final LocalDateTime AGORA = HOJE.atTime(14, 0);

    private static long sequencial = 100001;

    private Fabrica() {
    }

    static Cliente ana() {
        return new Cliente("Ana Souza", "529.982.247-25", "ana@email.com", HOJE);
    }

    static Cliente bruno() {
        return new Cliente("Bruno Carvalho", "111.444.777-35", "bruno@email.com", HOJE);
    }

    static ContaCorrente corrente(Cliente titular, String limite) {
        return new ContaCorrente(titular, sequencial++, new BigDecimal(limite), HOJE);
    }

    static ContaPoupanca poupanca(Cliente titular) {
        return new ContaPoupanca(titular, sequencial++, HOJE);
    }

    static <T extends Conta> T comSaldo(T conta, String saldo) {
        conta.depositar(new BigDecimal(saldo), "Saldo inicial", AGORA.minusDays(1));
        return conta;
    }

    static BigDecimal reais(String valor) {
        return new BigDecimal(valor);
    }
}
