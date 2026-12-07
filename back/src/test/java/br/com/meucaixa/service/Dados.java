package br.com.meucaixa.service;

import br.com.meucaixa.domain.Cliente;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.ContaCorrente;
import br.com.meucaixa.domain.ContaPoupanca;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Objetos para os testes de service. Os ids são atribuídos por reflexão,
 * fazendo o papel do banco (que é substituído por mocks nesses testes).
 */
final class Dados {

    /** 10/11/2026, 14h em São Paulo. */
    static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-11-10T17:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    static final LocalDate HOJE = LocalDate.now(RELOGIO);
    static final LocalDateTime AGORA = LocalDateTime.now(RELOGIO);

    private Dados() {
    }

    static Cliente cliente(long id, String nome, String cpf) {
        Cliente cliente = new Cliente(nome, cpf, nome.split(" ")[0].toLowerCase() + "@email.com", HOJE);
        ReflectionTestUtils.setField(cliente, "id", id);
        return cliente;
    }

    static Cliente ana() {
        return cliente(1L, "Ana Souza", "52998224725");
    }

    static Cliente bruno() {
        return cliente(2L, "Bruno Carvalho", "11144477735");
    }

    static ContaCorrente corrente(long id, Cliente titular, String saldo) {
        return comId(new ContaCorrente(titular, 100000 + id, BigDecimal.ZERO, HOJE), id, saldo);
    }

    static ContaPoupanca poupanca(long id, Cliente titular, String saldo) {
        return comId(new ContaPoupanca(titular, 100000 + id, HOJE), id, saldo);
    }

    private static <T extends Conta> T comId(T conta, long id, String saldo) {
        ReflectionTestUtils.setField(conta, "id", id);
        if (new BigDecimal(saldo).signum() > 0) {
            conta.depositar(new BigDecimal(saldo), "Saldo inicial", AGORA.minusDays(30));
        }
        return conta;
    }
}
