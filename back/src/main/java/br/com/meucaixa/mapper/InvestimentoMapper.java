package br.com.meucaixa.mapper;

import br.com.meucaixa.controller.response.InvestimentoResponse;
import br.com.meucaixa.controller.response.ProdutoResponse;
import br.com.meucaixa.controller.response.SimulacaoResponse;
import br.com.meucaixa.domain.Investimento;
import br.com.meucaixa.domain.ProdutoInvestimento;
import br.com.meucaixa.domain.Simulacao;

import java.time.LocalDate;

public final class InvestimentoMapper {

    private InvestimentoMapper() {
    }

    public static InvestimentoResponse toResponse(Investimento investimento, LocalDate hoje) {
        ProdutoInvestimento produto = investimento.getProduto();
        return new InvestimentoResponse(
                investimento.getId(),
                investimento.getConta().getId(),
                investimento.getConta().getNumero(),
                produto,
                produto.getNome(),
                produto.getTaxaAnual(),
                investimento.getValorAplicado(),
                investimento.getDataAplicacao(),
                investimento.dataLiberacao(),
                investimento.isLiberado(hoje),
                investimento.getStatus(),
                investimento.diasAplicados(hoje),
                investimento.rendimentoBruto(hoje),
                investimento.aliquotaIr(hoje),
                investimento.imposto(hoje),
                investimento.valorLiquido(hoje),
                investimento.getDataResgate());
    }

    public static ProdutoResponse toResponse(ProdutoInvestimento produto) {
        return new ProdutoResponse(produto, produto.getNome(), produto.getDescricao(), produto.getTaxaAnual(),
                produto.getCarenciaDias(), produto.isIsentoIr(), produto.getValorMinimo());
    }

    public static SimulacaoResponse toResponse(ProdutoInvestimento produto, Simulacao simulacao) {
        return new SimulacaoResponse(produto, simulacao.valorAplicado(), simulacao.dias(),
                simulacao.rendimentoBruto(), simulacao.aliquotaIr(), simulacao.imposto(), simulacao.valorLiquido());
    }
}
