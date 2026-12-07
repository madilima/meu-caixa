package br.com.meucaixa.service;

import br.com.meucaixa.controller.request.AbrirContaRequest;
import br.com.meucaixa.controller.request.PagamentoRequest;
import br.com.meucaixa.controller.request.TransferenciaRequest;
import br.com.meucaixa.controller.response.ComprovanteResponse;
import br.com.meucaixa.controller.response.ContaResponse;
import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.Cliente;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.Lancamento;
import br.com.meucaixa.domain.MeioTransferencia;
import br.com.meucaixa.domain.StatusInvestimento;
import br.com.meucaixa.domain.TipoConta;
import br.com.meucaixa.domain.TipoLancamento;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.exception.RegraNegocioException;
import br.com.meucaixa.repository.ChavePixRepository;
import br.com.meucaixa.repository.ContaRepository;
import br.com.meucaixa.repository.InvestimentoRepository;
import br.com.meucaixa.repository.LancamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários do ContaService com Mockito: os repositórios são mocks,
 * então o teste confere só a orquestração (o que é buscado, travado e salvo).
 */
@ExtendWith(MockitoExtension.class)
class ContaServiceTest {

    @Mock
    private ContaRepository contaRepository;
    @Mock
    private LancamentoRepository lancamentoRepository;
    @Mock
    private InvestimentoRepository investimentoRepository;
    @Mock
    private ChavePixRepository chavePixRepository;
    @Mock
    private ClienteService clienteService;
    @Mock
    private CarregadorDeContas carregadorDeContas;

    private ContaService contaService;

    @BeforeEach
    void setUp() {
        contaService = new ContaService(contaRepository, lancamentoRepository, investimentoRepository,
                chavePixRepository, clienteService, carregadorDeContas, Dados.RELOGIO);
    }

    @Test
    void abreContaCorrenteComNumeroDaSequenceELimitePadraoZero() {
        Cliente ana = Dados.ana();
        when(clienteService.buscar(1L)).thenReturn(ana);
        when(contaRepository.listar(1L)).thenReturn(List.of());
        when(contaRepository.proximoNumero()).thenReturn(100007L);
        when(contaRepository.save(any(Conta.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        ContaResponse conta = contaService.abrir(new AbrirContaRequest(1L, TipoConta.CORRENTE, null));

        assertThat(conta.tipo()).isEqualTo(TipoConta.CORRENTE);
        assertThat(conta.numero()).startsWith("100007-");
        assertThat(conta.limite()).isZero();
        assertThat(conta.titularNome()).isEqualTo("Ana Souza");
        assertThat(conta.dataAbertura()).isEqualTo(Dados.HOJE);
    }

    @Test
    void naoAbreSegundaContaAtivaDoMesmoTipo() {
        Cliente ana = Dados.ana();
        when(clienteService.buscar(1L)).thenReturn(ana);
        when(contaRepository.listar(1L)).thenReturn(List.of(Dados.poupanca(1L, ana, "0")));

        assertThatThrownBy(() -> contaService.abrir(new AbrirContaRequest(1L, TipoConta.POUPANCA, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já tem uma conta POUPANCA");
        verify(contaRepository, never()).save(any());
    }

    @Test
    void pagamentoTravaAContaESalvaOLancamento() {
        Conta conta = Dados.corrente(1L, Dados.ana(), "300.00");
        when(carregadorDeContas.travar(1L)).thenReturn(conta);
        when(lancamentoRepository.save(any(Lancamento.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        var resposta = contaService.pagar(1L,
                new PagamentoRequest("Conta de luz", new BigDecimal("120.00"), Categoria.CONTAS));

        assertThat(resposta.tipo()).isEqualTo(TipoLancamento.PAGAMENTO);
        assertThat(resposta.saldoApos()).isEqualByComparingTo("180.00");
        assertThat(resposta.dataHora()).isEqualTo(Dados.AGORA);
        assertThat(conta.getSaldo()).isEqualByComparingTo("180.00");
    }

    @Test
    void transferenciaSalvaODebitoEOCredito() {
        Conta origem = Dados.corrente(1L, Dados.ana(), "500.00");
        Conta destino = Dados.corrente(3L, Dados.bruno(), "0");
        when(contaRepository.buscarId("0001", "100003-0")).thenReturn(Optional.of(3L));
        when(carregadorDeContas.travarPar(1L, 3L)).thenReturn(new CarregadorDeContas.Par(origem, destino));

        ComprovanteResponse comprovante = contaService.transferir(new TransferenciaRequest(
                1L, "0001", "100003-0", new BigDecimal("200.00"), "Presente", Categoria.COMPRAS));

        ArgumentCaptor<Lancamento> salvos = ArgumentCaptor.forClass(Lancamento.class);
        verify(lancamentoRepository, times(2)).save(salvos.capture());
        assertThat(salvos.getAllValues())
                .extracting(Lancamento::getTipo)
                .containsExactly(TipoLancamento.TRANSFERENCIA_ENVIADA, TipoLancamento.TRANSFERENCIA_RECEBIDA);
        assertThat(comprovante.meio()).isEqualTo(MeioTransferencia.TRANSFERENCIA);
        assertThat(comprovante.destinoNome()).isEqualTo("Bruno Carvalho");
        assertThat(comprovante.saldoAposEnvio()).isEqualByComparingTo("300.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("200.00");
    }

    @Test
    void transferenciaParaContaInexistenteNaoTravaNada() {
        when(contaRepository.buscarId("0001", "999999-9")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contaService.transferir(new TransferenciaRequest(
                1L, "0001", "999999-9", BigDecimal.TEN, null, null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(carregadorDeContas, never()).travarPar(any(), any());
    }

    @Test
    void naoEncerraContaComInvestimentoAtivo() {
        Conta conta = Dados.corrente(1L, Dados.ana(), "0");
        when(carregadorDeContas.travar(1L)).thenReturn(conta);
        when(investimentoRepository.existsByContaIdAndStatus(1L, StatusInvestimento.ATIVO)).thenReturn(true);

        assertThatThrownBy(() -> contaService.encerrar(1L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Resgate os investimentos");
        assertThat(conta.isAtiva()).isTrue();
        verify(chavePixRepository, never()).deleteAll(any());
    }

    @Test
    void extratoComDataInicialDepoisDaFinalEhRecusado() {
        when(contaRepository.findById(1L)).thenReturn(Optional.of(Dados.corrente(1L, Dados.ana(), "0")));

        assertThatThrownBy(() -> contaService.extrato(1L, Dados.HOJE, Dados.HOJE.minusDays(1)))
                .isInstanceOf(RegraNegocioException.class);
        verify(lancamentoRepository, never()).extrato(any(), any(), any());
    }

    @Test
    void extratoSemDatasPegaOsUltimos30DiasESomaEntradasESaidas() {
        Conta conta = Dados.corrente(1L, Dados.ana(), "100.00");
        Lancamento saque = conta.sacar(new BigDecimal("40.00"), Dados.AGORA);
        when(contaRepository.findById(1L)).thenReturn(Optional.of(conta));
        when(lancamentoRepository.extrato(1L, Dados.HOJE.minusDays(29).atStartOfDay(),
                Dados.HOJE.plusDays(1).atStartOfDay())).thenReturn(List.of(saque));

        var extrato = contaService.extrato(1L, null, null);

        assertThat(extrato.inicio()).isEqualTo(Dados.HOJE.minusDays(29));
        assertThat(extrato.fim()).isEqualTo(Dados.HOJE);
        assertThat(extrato.totalSaidas()).isEqualByComparingTo("40.00");
        assertThat(extrato.totalEntradas()).isZero();
        assertThat(extrato.lancamentos()).hasSize(1);
    }
}
