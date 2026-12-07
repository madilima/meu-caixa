package br.com.meucaixa.service;

import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.exception.RegraNegocioException;
import br.com.meucaixa.repository.ContaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CarregadorDeContasTest {

    @Mock
    private ContaRepository contaRepository;

    @InjectMocks
    private CarregadorDeContas carregador;

    @Test
    void travaSempreDoMenorIdParaOMaiorParaEvitarDeadlock() {
        Conta cinco = Dados.corrente(5L, Dados.ana(), "0");
        Conta dois = Dados.corrente(2L, Dados.bruno(), "0");
        when(contaRepository.buscarParaAtualizar(5L)).thenReturn(Optional.of(cinco));
        when(contaRepository.buscarParaAtualizar(2L)).thenReturn(Optional.of(dois));

        CarregadorDeContas.Par par = carregador.travarPar(5L, 2L);

        // A origem continua sendo a 5, mas a conta 2 foi travada primeiro.
        assertThat(par.origem()).isSameAs(cinco);
        assertThat(par.destino()).isSameAs(dois);
        InOrder ordem = inOrder(contaRepository);
        ordem.verify(contaRepository).buscarParaAtualizar(2L);
        ordem.verify(contaRepository).buscarParaAtualizar(5L);
    }

    @Test
    void mesmaContaNemChegaAoBanco() {
        assertThatThrownBy(() -> carregador.travarPar(3L, 3L)).isInstanceOf(RegraNegocioException.class);
        verifyNoInteractions(contaRepository);
    }

    @Test
    void contaInexistenteVira404() {
        when(contaRepository.buscarParaAtualizar(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> carregador.travar(9L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Conta não encontrada");
    }
}
