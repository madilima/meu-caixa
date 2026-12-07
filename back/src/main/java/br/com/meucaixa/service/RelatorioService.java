package br.com.meucaixa.service;

import br.com.meucaixa.controller.response.ContaResponse;
import br.com.meucaixa.controller.response.FluxoMensalResponse;
import br.com.meucaixa.controller.response.GastoCategoriaResponse;
import br.com.meucaixa.controller.response.GastosResponse;
import br.com.meucaixa.controller.response.LancamentoResponse;
import br.com.meucaixa.controller.response.ResumoClienteResponse;
import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.Cliente;
import br.com.meucaixa.domain.GrupoCategoria;
import br.com.meucaixa.domain.Lancamento;
import br.com.meucaixa.domain.Natureza;
import br.com.meucaixa.domain.StatusConta;
import br.com.meucaixa.domain.StatusInvestimento;
import br.com.meucaixa.mapper.ClienteMapper;
import br.com.meucaixa.mapper.ContaMapper;
import br.com.meucaixa.mapper.LancamentoMapper;
import br.com.meucaixa.repository.ContaRepository;
import br.com.meucaixa.repository.InvestimentoRepository;
import br.com.meucaixa.repository.LancamentoRepository;
import br.com.meucaixa.repository.TotalPorCategoria;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Controle financeiro: painel do cliente, fluxo de receitas e despesas por mês
 * e gastos por categoria. Considera todas as contas do cliente juntas, e por
 * isso transferências entre elas (categoria TRANSFERENCIA) não contam como gasto.
 */
@Service
@RequiredArgsConstructor
public class RelatorioService {

    public static final int MESES_FLUXO = 6;
    public static final int QUANTIDADE_ULTIMOS = 8;
    public static final int QUANTIDADE_MAIORES_GASTOS = 5;

    private final ClienteService clienteService;
    private final ContaRepository contaRepository;
    private final LancamentoRepository lancamentoRepository;
    private final InvestimentoRepository investimentoRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ResumoClienteResponse resumo(Long clienteId) {
        Cliente cliente = clienteService.buscar(clienteId);
        LocalDate hoje = LocalDate.now(clock);
        YearMonth mesAtual = YearMonth.from(hoje);

        List<ContaResponse> contas = contaRepository.listar(clienteId).stream()
                .map(ContaMapper::toResponse)
                .toList();
        BigDecimal saldoEmContas = contas.stream()
                .filter(conta -> conta.status() == StatusConta.ATIVA)
                .map(ContaResponse::saldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal investido = investimentoRepository.listar(clienteId, StatusInvestimento.ATIVO).stream()
                .map(investimento -> investimento.valorLiquido(hoje))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<FluxoMensalResponse> fluxo = fluxoMensal(clienteId, mesAtual);

        List<LancamentoResponse> ultimos = lancamentoRepository
                .ultimosDoCliente(clienteId, PageRequest.of(0, QUANTIDADE_ULTIMOS)).stream()
                .map(LancamentoMapper::toResponse)
                .toList();

        return new ResumoClienteResponse(
                ClienteMapper.toResponse(cliente),
                contas,
                saldoEmContas,
                investido,
                saldoEmContas.add(investido),
                fluxo.get(fluxo.size() - 1),
                fluxo,
                gastosPorCategoria(clienteId, mesAtual),
                ultimos);
    }

    @Transactional(readOnly = true)
    public GastosResponse gastos(Long clienteId, YearMonth mes) {
        clienteService.buscar(clienteId);
        YearMonth referencia = mes == null ? YearMonth.now(clock) : mes;

        List<GastoCategoriaResponse> categorias = gastosPorCategoria(clienteId, referencia);
        BigDecimal total = somarGastos(categorias);
        BigDecimal totalAnterior = somarGastos(gastosPorCategoria(clienteId, referencia.minusMonths(1)));

        BigDecimal variacao = totalAnterior.signum() == 0 ? null
                : total.subtract(totalAnterior).multiply(BigDecimal.valueOf(100))
                        .divide(totalAnterior, 1, RoundingMode.HALF_UP);

        List<LancamentoResponse> maiores = lancamentoRepository
                .doCliente(clienteId, inicio(referencia), inicio(referencia.plusMonths(1))).stream()
                .filter(RelatorioService::isDespesa)
                .sorted(Comparator.comparing(Lancamento::getValor).reversed())
                .limit(QUANTIDADE_MAIORES_GASTOS)
                .map(LancamentoMapper::toResponse)
                .toList();

        return new GastosResponse(referencia, total, totalAnterior, variacao, categorias, maiores);
    }

    /** Soma por categoria feita no banco (GROUP BY) e percentual de cada uma no total do mês. */
    private List<GastoCategoriaResponse> gastosPorCategoria(Long clienteId, YearMonth mes) {
        List<TotalPorCategoria> totais = lancamentoRepository.totalPorCategoria(
                clienteId, inicio(mes), inicio(mes.plusMonths(1)), Categoria.despesas());

        BigDecimal total = totais.stream().map(TotalPorCategoria::total).reduce(BigDecimal.ZERO, BigDecimal::add);

        return totais.stream()
                .map(item -> new GastoCategoriaResponse(
                        item.categoria(),
                        item.categoria().getNome(),
                        item.total(),
                        item.total().multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP)))
                .toList();
    }

    /**
     * Receitas x despesas dos últimos meses (o atual inclusive). Uma consulta só
     * para o período todo; a separação por mês é feita aqui.
     */
    private List<FluxoMensalResponse> fluxoMensal(Long clienteId, YearMonth mesAtual) {
        YearMonth primeiro = mesAtual.minusMonths(MESES_FLUXO - 1);
        List<Lancamento> lancamentos =
                lancamentoRepository.doCliente(clienteId, inicio(primeiro), inicio(mesAtual.plusMonths(1)));

        List<FluxoMensalResponse> fluxo = new ArrayList<>();
        for (YearMonth mes = primeiro; !mes.isAfter(mesAtual); mes = mes.plusMonths(1)) {
            YearMonth atual = mes;
            List<Lancamento> doMes = lancamentos.stream()
                    .filter(lancamento -> YearMonth.from(lancamento.getDataHora()).equals(atual))
                    .toList();
            BigDecimal entradas = somarLancamentos(doMes.stream().filter(RelatorioService::isReceita).toList());
            BigDecimal saidas = somarLancamentos(doMes.stream().filter(RelatorioService::isDespesa).toList());
            fluxo.add(new FluxoMensalResponse(mes, entradas, saidas, entradas.subtract(saidas)));
        }
        return fluxo;
    }

    private static boolean isReceita(Lancamento lancamento) {
        return lancamento.getNatureza() == Natureza.CREDITO
                && lancamento.getCategoria().getGrupo() == GrupoCategoria.RECEITA;
    }

    private static boolean isDespesa(Lancamento lancamento) {
        return lancamento.getNatureza() == Natureza.DEBITO && lancamento.getCategoria().isDespesa();
    }

    private static BigDecimal somarLancamentos(List<Lancamento> lancamentos) {
        return lancamentos.stream().map(Lancamento::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal somarGastos(List<GastoCategoriaResponse> gastos) {
        return gastos.stream().map(GastoCategoriaResponse::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static LocalDateTime inicio(YearMonth mes) {
        return mes.atDay(1).atStartOfDay();
    }
}
