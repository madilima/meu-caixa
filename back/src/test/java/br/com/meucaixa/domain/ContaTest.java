package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static br.com.meucaixa.domain.Fabrica.AGORA;
import static br.com.meucaixa.domain.Fabrica.ana;
import static br.com.meucaixa.domain.Fabrica.bruno;
import static br.com.meucaixa.domain.Fabrica.comSaldo;
import static br.com.meucaixa.domain.Fabrica.corrente;
import static br.com.meucaixa.domain.Fabrica.poupanca;
import static br.com.meucaixa.domain.Fabrica.reais;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes unitários das contas: não sobem o Spring nem o banco. Mostram o
 * polimorfismo em ação: o mesmo método (sacar, pagar) se comporta diferente
 * na corrente e na poupança.
 */
class ContaTest {

    @Test
    void contaNovaComecaAtivaZeradaEComNumeroComDigito() {
        ContaCorrente conta = new ContaCorrente(ana(), 100001, reais("500.00"), Fabrica.HOJE);

        assertThat(conta.getSaldo()).isZero();
        assertThat(conta.isAtiva()).isTrue();
        assertThat(conta.getAgencia()).isEqualTo("0001");
        assertThat(conta.getNumero()).isEqualTo("100001-2");
        assertThat(conta.getTipo()).isEqualTo(TipoConta.CORRENTE);
    }

    @Test
    void depositoGeraLancamentoDeCreditoComOSaldoAtualizado() {
        Conta conta = corrente(ana(), "0");

        Lancamento lancamento = conta.depositar(reais("150.00"), "Salário", AGORA);

        assertThat(conta.getSaldo()).isEqualByComparingTo("150.00");
        assertThat(lancamento.getTipo()).isEqualTo(TipoLancamento.DEPOSITO);
        assertThat(lancamento.getNatureza()).isEqualTo(Natureza.CREDITO);
        assertThat(lancamento.getSaldoApos()).isEqualByComparingTo("150.00");
        assertThat(lancamento.getCategoria()).isEqualTo(Categoria.RECEITA);
        assertThat(lancamento.getDescricao()).isEqualTo("Salário");
    }

    @Test
    void naoAceitaValorZeroNegativoOuComMaisDeDuasCasas() {
        Conta conta = corrente(ana(), "0");

        assertThatThrownBy(() -> conta.depositar(reais("0"), null, AGORA))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("maior que zero");
        assertThatThrownBy(() -> conta.depositar(reais("-5"), null, AGORA))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> conta.depositar(reais("1.001"), null, AGORA))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("2 casas");
    }

    @Nested
    class ContaCorrenteComChequeEspecial {

        @Test
        void podeSacarAteOSaldoMaisOLimite() {
            ContaCorrente conta = comSaldo(corrente(ana(), "500.00"), "100.00");

            assertThat(conta.saldoDisponivel()).isEqualByComparingTo("600.00");

            conta.sacar(reais("600.00"), AGORA);

            assertThat(conta.getSaldo()).isEqualByComparingTo("-500.00");
            assertThat(conta.isUsandoChequeEspecial()).isTrue();
            assertThatThrownBy(() -> conta.sacar(reais("0.01"), AGORA))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("Saldo insuficiente");
        }

        @Test
        void naoPodeBaixarOLimiteAbaixoDoQueEstaEmUso() {
            ContaCorrente conta = corrente(ana(), "500.00");
            conta.sacar(reais("300.00"), AGORA);

            assertThatThrownBy(() -> conta.alterarLimite(reais("200.00")))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("R$ 300,00");

            conta.alterarLimite(reais("300.00"));
            assertThat(conta.getLimite()).isEqualByComparingTo("300.00");
        }

        @Test
        void limiteFicaEntreZeroEDezMil() {
            assertThatThrownBy(() -> corrente(ana(), "10000.01")).isInstanceOf(RegraNegocioException.class);
            assertThatThrownBy(() -> corrente(ana(), "-1")).isInstanceOf(RegraNegocioException.class);
        }

        @Test
        void pagamentoExigeCategoriaDeDespesa() {
            Conta conta = comSaldo(corrente(ana(), "0"), "200.00");

            Lancamento pagamento = conta.pagar("Conta de luz", reais("89.90"), Categoria.CONTAS, AGORA);

            assertThat(pagamento.getTipo()).isEqualTo(TipoLancamento.PAGAMENTO);
            assertThat(conta.getSaldo()).isEqualByComparingTo("110.10");
            assertThatThrownBy(() -> conta.pagar("Estorno?", reais("1.00"), Categoria.RECEITA, AGORA))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("categoria de despesa");
        }
    }

    @Nested
    class ContaPoupancaSemLimite {

        @Test
        void nuncaFicaNegativa() {
            ContaPoupanca conta = comSaldo(poupanca(ana()), "100.00");

            assertThat(conta.getLimite()).isZero();
            assertThatThrownBy(() -> conta.sacar(reais("100.01"), AGORA))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("Saldo insuficiente");
        }

        @Test
        void naoFazPagamentosNemTemLimiteParaAlterar() {
            ContaPoupanca conta = comSaldo(poupanca(ana()), "100.00");

            assertThatThrownBy(() -> conta.pagar("Luz", reais("10.00"), Categoria.CONTAS, AGORA))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("poupança não faz pagamentos");
            assertThatThrownBy(() -> conta.alterarLimite(reais("100.00")))
                    .isInstanceOf(RegraNegocioException.class);
            assertThat(conta.getSaldo()).isEqualByComparingTo("100.00");
        }
    }

    @Nested
    class Transferencias {

        @Test
        void paraOutraPessoaDebitaComACategoriaEscolhidaECreditaComoReceita() {
            Conta origem = comSaldo(corrente(ana(), "0"), "100.00");
            Conta destino = poupanca(bruno());

            Transferencia pix = origem.transferirPara(destino, reais("40.00"), MeioTransferencia.PIX,
                    "Almoço", Categoria.ALIMENTACAO, AGORA);

            assertThat(origem.getSaldo()).isEqualByComparingTo("60.00");
            assertThat(destino.getSaldo()).isEqualByComparingTo("40.00");
            assertThat(pix.debito().getTipo()).isEqualTo(TipoLancamento.PIX_ENVIADO);
            assertThat(pix.debito().getCategoria()).isEqualTo(Categoria.ALIMENTACAO);
            assertThat(pix.debito().getContraparte()).isEqualTo("Bruno Carvalho");
            assertThat(pix.credito().getTipo()).isEqualTo(TipoLancamento.PIX_RECEBIDO);
            assertThat(pix.credito().getCategoria()).isEqualTo(Categoria.RECEITA);
            assertThat(pix.credito().getContraparte()).isEqualTo("Ana Souza");
            assertThat(pix.debito().getCodigoOperacao()).isEqualTo(pix.credito().getCodigoOperacao());
        }

        @Test
        void entreContasDoMesmoTitularSempreViraCategoriaInterna() {
            Cliente ana = ana();
            Conta corrente = comSaldo(corrente(ana, "0"), "100.00");
            Conta poupanca = poupanca(ana);

            Transferencia transferencia = corrente.transferirPara(poupanca, reais("30.00"),
                    MeioTransferencia.TRANSFERENCIA, null, Categoria.LAZER, AGORA);

            assertThat(List.of(transferencia.debito(), transferencia.credito()))
                    .extracting(Lancamento::getCategoria)
                    .containsOnly(Categoria.TRANSFERENCIA);
        }

        @Test
        void semCategoriaUsaOutros() {
            Conta origem = comSaldo(corrente(ana(), "0"), "100.00");

            Transferencia transferencia = origem.transferirPara(corrente(bruno(), "0"), reais("10.00"),
                    MeioTransferencia.TRANSFERENCIA, null, null, AGORA);

            assertThat(transferencia.debito().getCategoria()).isEqualTo(Categoria.OUTROS);
        }

        @Test
        void naoTransfereParaAMesmaContaNemParaContaEncerrada() {
            Conta origem = comSaldo(corrente(ana(), "0"), "100.00");
            Conta encerrada = poupanca(bruno());
            encerrada.encerrar();

            assertThatThrownBy(() -> origem.transferirPara(origem, reais("1.00"), MeioTransferencia.PIX, null, null, AGORA))
                    .isInstanceOf(RegraNegocioException.class).hasMessageContaining("mesma");
            assertThatThrownBy(() -> origem.transferirPara(encerrada, reais("1.00"), MeioTransferencia.PIX, null, null, AGORA))
                    .isInstanceOf(RegraNegocioException.class).hasMessageContaining("encerrada");
            assertThat(origem.getSaldo()).isEqualByComparingTo("100.00");
        }

        @Test
        void semSaldoNadaMudaEmNenhumaDasContas() {
            Conta origem = comSaldo(poupanca(ana()), "10.00");
            Conta destino = poupanca(bruno());

            assertThatThrownBy(() -> origem.transferirPara(destino, reais("10.01"), MeioTransferencia.PIX, null, null, AGORA))
                    .isInstanceOf(RegraNegocioException.class);
            assertThat(origem.getSaldo()).isEqualByComparingTo("10.00");
            assertThat(destino.getSaldo()).isZero();
        }
    }

    @Test
    void soEncerraContaZeradaEDepoisNaoMovimentaMais() {
        Conta conta = comSaldo(corrente(ana(), "0"), "50.00");

        assertThatThrownBy(conta::encerrar)
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("saldo zero");

        conta.sacar(reais("50.00"), AGORA);
        conta.encerrar();

        assertThat(conta.getStatus()).isEqualTo(StatusConta.ENCERRADA);
        assertThatThrownBy(() -> conta.depositar(reais("1.00"), null, AGORA))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("encerrada");
    }
}
