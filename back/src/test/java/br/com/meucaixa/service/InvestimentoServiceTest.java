package br.com.meucaixa.service;

import br.com.meucaixa.controller.request.AplicarRequest;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.Investimento;
import br.com.meucaixa.domain.Lancamento;
import br.com.meucaixa.domain.ProdutoInvestimento;
import br.com.meucaixa.domain.StatusInvestimento;
import br.com.meucaixa.domain.TipoLancamento;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.exception.RegraNegocioException;
import br.com.meucaixa.repository.InvestimentoRepository;
import br.com.meucaixa.repository.LancamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvestimentoServiceTest {

    @Mock
    private InvestimentoRepository investimentoRepository;
    @Mock
    private LancamentoRepository lancamentoRepository;
    @Mock
    private CarregadorDeContas carregadorDeContas;

    private InvestimentoService investimentoService;

    @BeforeEach
    void setUp() {
        investimentoService = new InvestimentoService(investimentoRepository, lancamentoRepository,
                carregadorDeContas, Dados.RELOGIO);
    }

    @Test
    void aplicarSalvaODebitoEOInvestimento() {
        Conta conta = Dados.corrente(1L, Dados.ana(), "3000.00");
        when(carregadorDeContas.travar(1L)).thenReturn(conta);
        when(investimentoRepository.save(any(Investimento.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        var resposta = investimentoService.aplicar(
                new AplicarRequest(1L, ProdutoInvestimento.LCI_90, new BigDecimal("2000.00")));

        ArgumentCaptor<Lancamento> debito = ArgumentCaptor.forClass(Lancamento.class);
        verify(lancamentoRepository).save(debito.capture());
        assertThat(debito.getValue().getTipo()).isEqualTo(TipoLancamento.APLICACAO);
        assertThat(conta.getSaldo()).isEqualByComparingTo("1000.00");
        assertThat(resposta.status()).isEqualTo(StatusInvestimento.ATIVO);
        assertThat(resposta.dataLiberacao()).isEqualTo(Dados.HOJE.plusDays(90));
        assertThat(resposta.liberado()).isFalse();
    }

    @Test
    void aplicacaoRecusadaNaoSalvaNada() {
        when(carregadorDeContas.travar(1L)).thenReturn(Dados.corrente(1L, Dados.ana(), "100.00"));

        assertThatThrownBy(() -> investimentoService.aplicar(
                new AplicarRequest(1L, ProdutoInvestimento.CDB_LIQUIDEZ_DIARIA, new BigDecimal("500.00"))))
                .isInstanceOf(RegraNegocioException.class);
        verify(lancamentoRepository, never()).save(any());
        verify(investimentoRepository, never()).save(any());
    }

    @Test
    void resgatarCreditaAContaComOValorLiquidoDeHoje() {
        Conta conta = Dados.corrente(1L, Dados.ana(), "1000.00");
        // Aplicado há exatamente um ano (pelo relógio fixo dos testes).
        Investimento cdb = conta.aplicar(ProdutoInvestimento.CDB_LIQUIDEZ_DIARIA, new BigDecimal("1000.00"),
                Dados.AGORA.minusDays(365)).investimento();
        when(investimentoRepository.findById(7L)).thenReturn(Optional.of(cdb));

        var resposta = investimentoService.resgatar(7L);

        verify(carregadorDeContas).travar(1L);
        verify(lancamentoRepository).save(any(Lancamento.class));
        assertThat(resposta.status()).isEqualTo(StatusInvestimento.RESGATADO);
        assertThat(resposta.valorLiquido()).isEqualByComparingTo("1094.88");
        assertThat(conta.getSaldo()).isEqualByComparingTo("1094.88");
    }

    @Test
    void resgatarInvestimentoInexistenteVira404() {
        when(investimentoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> investimentoService.resgatar(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void listaOsQuatroProdutos() {
        assertThat(investimentoService.produtos())
                .extracting(produto -> produto.codigo())
                .containsExactly(ProdutoInvestimento.values());
    }
}
