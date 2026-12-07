package br.com.meucaixa.service;

import br.com.meucaixa.controller.response.GastoCategoriaResponse;
import br.com.meucaixa.controller.response.GastosResponse;
import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.Lancamento;
import br.com.meucaixa.domain.MeioTransferencia;
import br.com.meucaixa.repository.ContaRepository;
import br.com.meucaixa.repository.InvestimentoRepository;
import br.com.meucaixa.repository.LancamentoRepository;
import br.com.meucaixa.repository.TotalPorCategoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelatorioServiceTest {

    private static final YearMonth NOVEMBRO = YearMonth.of(2026, 11);

    @Mock
    private ClienteService clienteService;
    @Mock
    private ContaRepository contaRepository;
    @Mock
    private LancamentoRepository lancamentoRepository;
    @Mock
    private InvestimentoRepository investimentoRepository;

    private RelatorioService relatorioService;

    @BeforeEach
    void setUp() {
        relatorioService = new RelatorioService(clienteService, contaRepository, lancamentoRepository,
                investimentoRepository, Dados.RELOGIO);
    }

    @Test
    void calculaPercentualDeCadaCategoriaEVariacaoSobreOMesAnterior() {
        when(lancamentoRepository.totalPorCategoria(eq(1L), eq(inicio(NOVEMBRO)), eq(inicio(NOVEMBRO.plusMonths(1))), any()))
                .thenReturn(List.of(
                        new TotalPorCategoria(Categoria.MORADIA, new BigDecimal("1500.00")),
                        new TotalPorCategoria(Categoria.ALIMENTACAO, new BigDecimal("900.00")),
                        new TotalPorCategoria(Categoria.LAZER, new BigDecimal("600.00"))));
        when(lancamentoRepository.totalPorCategoria(eq(1L), eq(inicio(NOVEMBRO.minusMonths(1))), eq(inicio(NOVEMBRO)), any()))
                .thenReturn(List.of(new TotalPorCategoria(Categoria.MORADIA, new BigDecimal("2500.00"))));
        when(lancamentoRepository.doCliente(1L, inicio(NOVEMBRO), inicio(NOVEMBRO.plusMonths(1))))
                .thenReturn(List.of());

        GastosResponse gastos = relatorioService.gastos(1L, NOVEMBRO);

        assertThat(gastos.total()).isEqualByComparingTo("3000.00");
        assertThat(gastos.categorias())
                .extracting(GastoCategoriaResponse::percentual)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("50.0"), new BigDecimal("30.0"), new BigDecimal("20.0"));
        // De R$ 2.500 para R$ 3.000: +20%.
        assertThat(gastos.variacao()).isEqualByComparingTo("20.0");
    }

    @Test
    void maioresGastosIgnoramReceitasEMovimentacoesInternas() {
        Conta corrente = Dados.corrente(1L, Dados.ana(), "5000.00");
        Conta poupanca = Dados.poupanca(2L, corrente.getTitular(), "0");
        LocalDateTime dia = NOVEMBRO.atDay(5).atTime(10, 0);
        Lancamento salario = corrente.depositar(new BigDecimal("4000.00"), "Salário", dia);
        Lancamento reserva = corrente.transferirPara(poupanca, new BigDecimal("3000.00"),
                MeioTransferencia.TRANSFERENCIA, null, null, dia).debito();
        Lancamento mercado = corrente.pagar("Mercado", new BigDecimal("350.00"), Categoria.ALIMENTACAO, dia);
        Lancamento luz = corrente.pagar("Luz", new BigDecimal("120.00"), Categoria.CONTAS, dia);

        when(lancamentoRepository.totalPorCategoria(eq(1L), any(), any(), any())).thenReturn(List.of());
        when(lancamentoRepository.doCliente(1L, inicio(NOVEMBRO), inicio(NOVEMBRO.plusMonths(1))))
                .thenReturn(List.of(salario, reserva, luz, mercado));

        GastosResponse gastos = relatorioService.gastos(1L, NOVEMBRO);

        assertThat(gastos.maioresGastos()).extracting(lancamento -> lancamento.descricao())
                .containsExactly("Mercado", "Luz");
        assertThat(gastos.variacao()).isNull();
    }

    private static LocalDateTime inicio(YearMonth mes) {
        return mes.atDay(1).atStartOfDay();
    }
}
