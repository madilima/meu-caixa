package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static br.com.meucaixa.domain.Fabrica.AGORA;
import static br.com.meucaixa.domain.Fabrica.ana;
import static br.com.meucaixa.domain.Fabrica.comSaldo;
import static br.com.meucaixa.domain.Fabrica.corrente;
import static br.com.meucaixa.domain.Fabrica.reais;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvestimentoTest {

    @Test
    void aplicarDebitaAContaECriaOInvestimentoAtivo() {
        Conta conta = comSaldo(corrente(ana(), "0"), "2000.00");

        Aplicacao aplicacao = conta.aplicar(ProdutoInvestimento.CDB_LIQUIDEZ_DIARIA, reais("1500.00"), AGORA);

        assertThat(conta.getSaldo()).isEqualByComparingTo("500.00");
        assertThat(aplicacao.debito().getTipo()).isEqualTo(TipoLancamento.APLICACAO);
        assertThat(aplicacao.debito().getCategoria()).isEqualTo(Categoria.INVESTIMENTO);
        assertThat(aplicacao.investimento().isAtivo()).isTrue();
        assertThat(aplicacao.investimento().getDataAplicacao()).isEqualTo(Fabrica.HOJE);
    }

    @Test
    void exigeOValorMinimoDoProdutoENaoMexeNoSaldo() {
        Conta conta = comSaldo(corrente(ana(), "0"), "2000.00");

        assertThatThrownBy(() -> conta.aplicar(ProdutoInvestimento.LCI_90, reais("999.99"), AGORA))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("R$ 1.000,00");
        assertThat(conta.getSaldo()).isEqualByComparingTo("2000.00");
    }

    @Test
    void naoAplicaMaisDoQueOSaldoDisponivel() {
        Conta conta = comSaldo(corrente(ana(), "100.00"), "100.00");

        assertThatThrownBy(() -> conta.aplicar(ProdutoInvestimento.TESOURO_SELIC, reais("200.01"), AGORA))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Saldo insuficiente");
    }

    @Test
    void rendeJurosCompostosPorDiaCorrido() {
        ProdutoInvestimento cdb = ProdutoInvestimento.CDB_LIQUIDEZ_DIARIA; // 11,5% a.a.

        assertThat(cdb.rendimentoBruto(reais("1000.00"), 0)).isEqualByComparingTo("0.00");
        assertThat(cdb.rendimentoBruto(reais("1000.00"), 365)).isEqualByComparingTo("115.00");
        // Dois anos: 1,115² - 1 = 24,3225% (juros sobre juros, não 23%).
        assertThat(cdb.rendimentoBruto(reais("1000.00"), 730)).isEqualByComparingTo("243.23");
    }

    @ParameterizedTest
    @CsvSource({"1, 0.225", "180, 0.225", "181, 0.200", "360, 0.200", "361, 0.175", "720, 0.175", "721, 0.150"})
    void impostoDeRendaSegueATabelaRegressiva(long dias, String aliquota) {
        assertThat(RegimeTributario.REGRESSIVO.aliquota(dias)).isEqualByComparingTo(aliquota);
        assertThat(RegimeTributario.ISENTO.aliquota(dias)).isZero();
    }

    @Test
    void simulacaoDescontaOImpostoDoRendimento() {
        Simulacao simulacao = ProdutoInvestimento.CDB_LIQUIDEZ_DIARIA.simular(reais("1000.00"), 365);

        assertThat(simulacao.rendimentoBruto()).isEqualByComparingTo("115.00");
        assertThat(simulacao.aliquotaIr()).isEqualByComparingTo("0.175");
        assertThat(simulacao.imposto()).isEqualByComparingTo("20.12");
        assertThat(simulacao.valorLiquido()).isEqualByComparingTo("1094.88");
    }

    @Test
    void lciTemCarenciaEIsencaoDeImposto() {
        Conta conta = comSaldo(corrente(ana(), "0"), "5000.00");
        Investimento lci = conta.aplicar(ProdutoInvestimento.LCI_90, reais("1000.00"), AGORA).investimento();

        LocalDateTime dia89 = AGORA.plusDays(89);
        assertThat(lci.isLiberado(dia89.toLocalDate())).isFalse();
        assertThatThrownBy(() -> lci.resgatar(dia89))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("liberado em 08/02/2027");

        LocalDateTime dia90 = AGORA.plusDays(90);
        assertThat(lci.imposto(dia90.toLocalDate())).isZero();
        Lancamento credito = lci.resgatar(dia90);
        assertThat(credito.getValor()).isEqualByComparingTo(reais("1000.00").add(lci.getRendimentoResgate()));
    }

    @Test
    void resgateDevolveOLiquidoParaAContaECongelaOsValores() {
        Conta conta = comSaldo(corrente(ana(), "0"), "1000.00");
        Investimento cdb = conta.aplicar(ProdutoInvestimento.CDB_LIQUIDEZ_DIARIA, reais("1000.00"), AGORA)
                .investimento();
        LocalDateTime umAnoDepois = AGORA.plusDays(365);

        Lancamento credito = cdb.resgatar(umAnoDepois);

        assertThat(credito.getTipo()).isEqualTo(TipoLancamento.RESGATE);
        assertThat(credito.getValor()).isEqualByComparingTo("1094.88");
        assertThat(conta.getSaldo()).isEqualByComparingTo("1094.88");
        assertThat(cdb.getStatus()).isEqualTo(StatusInvestimento.RESGATADO);
        assertThat(cdb.getImpostoResgate()).isEqualByComparingTo("20.12");

        // Depois do resgate, o rendimento não muda mais com o passar dos dias.
        BigDecimal rendimentoDepois = cdb.rendimentoBruto(umAnoDepois.toLocalDate().plusDays(100));
        assertThat(rendimentoDepois).isEqualByComparingTo("115.00");
        assertThatThrownBy(() -> cdb.resgatar(umAnoDepois))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("já foi resgatado");
    }
}
