package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static br.com.meucaixa.domain.Fabrica.AGORA;
import static br.com.meucaixa.domain.Fabrica.HOJE;
import static br.com.meucaixa.domain.Fabrica.ana;
import static br.com.meucaixa.domain.Fabrica.bruno;
import static br.com.meucaixa.domain.Fabrica.corrente;
import static br.com.meucaixa.domain.Fabrica.poupanca;
import static br.com.meucaixa.domain.Fabrica.reais;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PixTest {

    // ---------- Chaves ----------

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "CPF      | 529.982.247-25    | 52998224725",
            "EMAIL    | Ana@Email.COM     | ana@email.com",
            "TELEFONE | (51) 98888-7777   | +5551988887777",
            "TELEFONE | +55 51 3333-4444  | +555133334444",
    })
    void cadaTipoDeChaveNormalizaDoSeuJeito(TipoChavePix tipo, String digitado, String esperado) {
        ChavePix chave = new ChavePix(corrente(ana(), "0"), tipo, digitado, AGORA);

        assertThat(chave.getValor()).isEqualTo(esperado);
    }

    @Test
    void chaveAleatoriaEGeradaPeloBanco() {
        ChavePix chave = new ChavePix(corrente(ana(), "0"), TipoChavePix.ALEATORIA, "ignorado", AGORA);

        assertThat(chave.getValor()).matches("[0-9a-f-]{36}");
    }

    @Test
    void chaveCpfPrecisaSerDoTitular() {
        assertThatThrownBy(() -> new ChavePix(corrente(ana(), "0"), TipoChavePix.CPF, "111.444.777-35", AGORA))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("CPF do titular");
    }

    @ParameterizedTest
    @CsvSource({"EMAIL, ana@", "EMAIL, sem-arroba.com", "TELEFONE, 9999-8888", "CPF, 123.456.789-00"})
    void recusaChavesMalFormadas(TipoChavePix tipo, String valor) {
        assertThatThrownBy(() -> new ChavePix(corrente(ana(), "0"), tipo, valor, AGORA))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void contaPodeTerNoMaximoCincoChaves() {
        assertThatCode(() -> RegrasPix.validarNovaChave(4)).doesNotThrowAnyException();
        assertThatThrownBy(() -> RegrasPix.validarNovaChave(5))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("5 chaves");
    }

    // ---------- Limites de envio ----------

    @ParameterizedTest
    @CsvSource({"19:59, false", "20:00, true", "23:30, true", "05:59, true", "06:00, false", "14:00, false"})
    void horarioNoturnoVaiDas20hAs6h(LocalTime hora, boolean noturno) {
        assertThat(RegrasPix.isHorarioNoturno(hora)).isEqualTo(noturno);
    }

    @Test
    void aNoiteOLimiteEDeMilReaisPorPix() {
        Conta origem = corrente(ana(), "0");
        Conta destino = corrente(bruno(), "0");
        LocalDateTime noite = HOJE.atTime(22, 0);

        assertThatCode(() -> RegrasPix.validarEnvio(origem, destino, reais("1000.00"), BigDecimal.ZERO, noite))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> RegrasPix.validarEnvio(origem, destino, reais("1000.01"), BigDecimal.ZERO, noite))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("20h às 6h");
        assertThatCode(() -> RegrasPix.validarEnvio(origem, destino, reais("3000.00"), BigDecimal.ZERO, AGORA))
                .doesNotThrowAnyException();
    }

    @Test
    void limiteDiarioConsideraOQueJaFoiEnviadoHoje() {
        Conta origem = corrente(ana(), "0");
        Conta destino = corrente(bruno(), "0");

        assertThatCode(() -> RegrasPix.validarEnvio(origem, destino, reais("1000.00"), reais("4000.00"), AGORA))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> RegrasPix.validarEnvio(origem, destino, reais("1000.01"), reais("4000.00"), AGORA))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("R$ 1.000,00");
    }

    @Test
    void limitesNaoValemEntreContasDoMesmoTitular() {
        Cliente ana = ana();
        Conta corrente = corrente(ana, "0");
        Conta poupanca = poupanca(ana);

        assertThatCode(() -> RegrasPix.validarEnvio(corrente, poupanca, reais("9000.00"), reais("5000.00"),
                HOJE.atTime(23, 0))).doesNotThrowAnyException();
    }
}
