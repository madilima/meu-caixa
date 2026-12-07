package br.com.meucaixa.service;

import br.com.meucaixa.controller.request.AbrirContaRequest;
import br.com.meucaixa.controller.request.DepositoRequest;
import br.com.meucaixa.controller.request.PagamentoRequest;
import br.com.meucaixa.controller.request.SaqueRequest;
import br.com.meucaixa.controller.request.TransferenciaRequest;
import br.com.meucaixa.controller.response.ComprovanteResponse;
import br.com.meucaixa.controller.response.ContaResponse;
import br.com.meucaixa.controller.response.ExtratoResponse;
import br.com.meucaixa.controller.response.LancamentoResponse;
import br.com.meucaixa.domain.Cliente;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.ContaCorrente;
import br.com.meucaixa.domain.ContaPoupanca;
import br.com.meucaixa.domain.Lancamento;
import br.com.meucaixa.domain.MeioTransferencia;
import br.com.meucaixa.domain.StatusInvestimento;
import br.com.meucaixa.domain.TipoConta;
import br.com.meucaixa.domain.Transferencia;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.exception.RegraNegocioException;
import br.com.meucaixa.mapper.ContaMapper;
import br.com.meucaixa.mapper.LancamentoMapper;
import br.com.meucaixa.repository.ChavePixRepository;
import br.com.meucaixa.repository.ContaRepository;
import br.com.meucaixa.repository.InvestimentoRepository;
import br.com.meucaixa.repository.LancamentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Casos de uso de conta. As regras ficam nas entidades (Conta e subclasses);
 * aqui buscamos os dados, chamamos o domínio e gravamos os lançamentos gerados.
 */
@Service
@RequiredArgsConstructor
public class ContaService {

    public static final int DIAS_EXTRATO_PADRAO = 30;
    public static final int DIAS_EXTRATO_MAXIMO = 366;

    private final ContaRepository contaRepository;
    private final LancamentoRepository lancamentoRepository;
    private final InvestimentoRepository investimentoRepository;
    private final ChavePixRepository chavePixRepository;
    private final ClienteService clienteService;
    private final CarregadorDeContas carregadorDeContas;
    private final Clock clock;

    /** Um cliente pode ter no máximo uma conta ativa de cada tipo. */
    @Transactional
    public ContaResponse abrir(AbrirContaRequest request) {
        Cliente cliente = clienteService.buscar(request.clienteId());

        boolean jaTem = contaRepository.listar(cliente.getId()).stream()
                .anyMatch(conta -> conta.isAtiva() && conta.getTipo() == request.tipo());
        if (jaTem) {
            throw new RegraNegocioException("O cliente já tem uma conta " + request.tipo() + " ativa");
        }

        long sequencial = contaRepository.proximoNumero();
        LocalDate hoje = LocalDate.now(clock);
        Conta conta;
        if (request.tipo() == TipoConta.CORRENTE) {
            BigDecimal limite = request.limite() == null ? BigDecimal.ZERO : request.limite();
            conta = new ContaCorrente(cliente, sequencial, limite, hoje);
        } else {
            if (request.limite() != null && request.limite().signum() > 0) {
                throw new RegraNegocioException("Conta poupança não tem limite de cheque especial");
            }
            conta = new ContaPoupanca(cliente, sequencial, hoje);
        }

        return ContaMapper.toResponse(contaRepository.save(conta));
    }

    @Transactional(readOnly = true)
    public List<ContaResponse> listar(Long clienteId) {
        return contaRepository.listar(clienteId).stream()
                .map(ContaMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ContaResponse detalhar(Long id) {
        return ContaMapper.toResponse(buscar(id));
    }

    @Transactional
    public LancamentoResponse depositar(Long contaId, DepositoRequest request) {
        Conta conta = carregadorDeContas.travar(contaId);
        return salvar(conta.depositar(request.valor(), request.descricao(), agora()));
    }

    @Transactional
    public LancamentoResponse sacar(Long contaId, SaqueRequest request) {
        Conta conta = carregadorDeContas.travar(contaId);
        return salvar(conta.sacar(request.valor(), agora()));
    }

    @Transactional
    public LancamentoResponse pagar(Long contaId, PagamentoRequest request) {
        Conta conta = carregadorDeContas.travar(contaId);
        return salvar(conta.pagar(request.descricao(), request.valor(), request.categoria(), agora()));
    }

    /** Transferência por agência e número. Tudo numa transação: ou sai e entra, ou nada acontece. */
    @Transactional
    public ComprovanteResponse transferir(TransferenciaRequest request) {
        Long destinoId = contaRepository.buscarId(request.agencia(), request.numero())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Conta " + request.agencia() + " / " + request.numero() + " não encontrada"));

        CarregadorDeContas.Par contas = carregadorDeContas.travarPar(request.contaOrigemId(), destinoId);
        Transferencia transferencia = contas.origem().transferirPara(contas.destino(), request.valor(),
                MeioTransferencia.TRANSFERENCIA, request.descricao(), request.categoria(), agora());

        lancamentoRepository.save(transferencia.debito());
        lancamentoRepository.save(transferencia.credito());
        return LancamentoMapper.toComprovante(transferencia);
    }

    @Transactional
    public ContaResponse alterarLimite(Long contaId, BigDecimal limite) {
        Conta conta = carregadorDeContas.travar(contaId);
        conta.alterarLimite(limite);
        return ContaMapper.toResponse(conta);
    }

    /** Encerra a conta e libera as chaves Pix dela, que podem ser cadastradas em outra conta. */
    @Transactional
    public ContaResponse encerrar(Long contaId) {
        Conta conta = carregadorDeContas.travar(contaId);

        if (investimentoRepository.existsByContaIdAndStatus(contaId, StatusInvestimento.ATIVO)) {
            throw new RegraNegocioException("Resgate os investimentos da conta antes de encerrá-la");
        }

        conta.encerrar();
        chavePixRepository.deleteAll(chavePixRepository.findByContaId(contaId));
        return ContaMapper.toResponse(conta);
    }

    /** Extrato entre duas datas (inclusive). Sem datas, os últimos 30 dias. */
    @Transactional(readOnly = true)
    public ExtratoResponse extrato(Long contaId, LocalDate inicio, LocalDate fim) {
        Conta conta = buscar(contaId);
        LocalDate ate = fim == null ? LocalDate.now(clock) : fim;
        LocalDate de = inicio == null ? ate.minusDays(DIAS_EXTRATO_PADRAO - 1) : inicio;

        if (de.isAfter(ate)) {
            throw new RegraNegocioException("A data inicial deve ser anterior ou igual à final");
        }
        if (ChronoUnit.DAYS.between(de, ate) >= DIAS_EXTRATO_MAXIMO) {
            throw new RegraNegocioException("O extrato pode ter no máximo " + DIAS_EXTRATO_MAXIMO + " dias");
        }

        List<Lancamento> lancamentos =
                lancamentoRepository.extrato(contaId, de.atStartOfDay(), ate.plusDays(1).atStartOfDay());

        BigDecimal entradas = somar(lancamentos, true);
        BigDecimal saidas = somar(lancamentos, false);

        return new ExtratoResponse(ContaMapper.toResponse(conta), de, ate, entradas, saidas,
                lancamentos.stream().map(LancamentoMapper::toResponse).toList());
    }

    private static BigDecimal somar(List<Lancamento> lancamentos, boolean creditos) {
        return lancamentos.stream()
                .filter(lancamento -> lancamento.isCredito() == creditos)
                .map(Lancamento::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private LancamentoResponse salvar(Lancamento lancamento) {
        return LancamentoMapper.toResponse(lancamentoRepository.save(lancamento));
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(clock);
    }

    private Conta buscar(Long id) {
        return contaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada"));
    }
}
