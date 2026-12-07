package br.com.meucaixa.service;

import br.com.meucaixa.controller.request.AplicarRequest;
import br.com.meucaixa.controller.response.InvestimentoResponse;
import br.com.meucaixa.controller.response.ProdutoResponse;
import br.com.meucaixa.controller.response.SimulacaoResponse;
import br.com.meucaixa.domain.Aplicacao;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.Investimento;
import br.com.meucaixa.domain.ProdutoInvestimento;
import br.com.meucaixa.domain.StatusInvestimento;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.mapper.InvestimentoMapper;
import br.com.meucaixa.repository.InvestimentoRepository;
import br.com.meucaixa.repository.LancamentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InvestimentoService {

    private final InvestimentoRepository investimentoRepository;
    private final LancamentoRepository lancamentoRepository;
    private final CarregadorDeContas carregadorDeContas;
    private final Clock clock;

    public List<ProdutoResponse> produtos() {
        return Arrays.stream(ProdutoInvestimento.values())
                .map(InvestimentoMapper::toResponse)
                .toList();
    }

    public SimulacaoResponse simular(ProdutoInvestimento produto, BigDecimal valor, int dias) {
        return InvestimentoMapper.toResponse(produto, produto.simular(valor, dias));
    }

    /** Debita a conta e cria o investimento na mesma transação. */
    @Transactional
    public InvestimentoResponse aplicar(AplicarRequest request) {
        Conta conta = carregadorDeContas.travar(request.contaId());
        LocalDateTime agora = LocalDateTime.now(clock);

        Aplicacao aplicacao = conta.aplicar(request.produto(), request.valor(), agora);
        lancamentoRepository.save(aplicacao.debito());
        Investimento investimento = investimentoRepository.save(aplicacao.investimento());

        return InvestimentoMapper.toResponse(investimento, agora.toLocalDate());
    }

    @Transactional(readOnly = true)
    public List<InvestimentoResponse> listar(Long clienteId, StatusInvestimento status) {
        LocalDate hoje = LocalDate.now(clock);
        return investimentoRepository.listar(clienteId, status).stream()
                .map(investimento -> InvestimentoMapper.toResponse(investimento, hoje))
                .toList();
    }

    /** Resgate total: o valor líquido (aplicado + rendimento - IR) volta para a conta de origem. */
    @Transactional
    public InvestimentoResponse resgatar(Long id) {
        Investimento investimento = investimentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Investimento não encontrado"));
        // Trava a conta que vai receber o dinheiro antes de mexer no saldo.
        carregadorDeContas.travar(investimento.getConta().getId());
        LocalDateTime agora = LocalDateTime.now(clock);

        lancamentoRepository.save(investimento.resgatar(agora));
        return InvestimentoMapper.toResponse(investimento, agora.toLocalDate());
    }
}
