package br.com.meucaixa.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CpfTest {

    @ParameterizedTest
    @ValueSource(strings = {"529.982.247-25", "52998224725", "111.444.777-35", " 390.533.447-05 "})
    void deveAceitarCpfsComDigitosVerificadoresCorretos(String cpf) {
        assertThat(Cpf.isValido(cpf)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"529.982.247-26", "111.111.111-11", "1234567890", "", "abc"})
    void deveRecusarCpfsInvalidos(String cpf) {
        assertThat(Cpf.isValido(cpf)).isFalse();
    }

    @Test
    void deveNormalizarEMascarar() {
        assertThat(Cpf.normalizar("529.982.247-25")).isEqualTo("52998224725");
        assertThat(Cpf.mascarar("52998224725")).isEqualTo("***.982.247-**");
    }
}
