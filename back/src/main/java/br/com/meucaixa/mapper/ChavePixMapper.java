package br.com.meucaixa.mapper;

import br.com.meucaixa.controller.response.ChavePixResponse;
import br.com.meucaixa.controller.response.ConsultaChaveResponse;
import br.com.meucaixa.domain.ChavePix;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.Cpf;

public final class ChavePixMapper {

    private ChavePixMapper() {
    }

    public static ChavePixResponse toResponse(ChavePix chave) {
        Conta conta = chave.getConta();
        return new ChavePixResponse(chave.getId(), chave.getTipo(), chave.getValor(), conta.getId(),
                conta.getNumero(), conta.getTipo(), chave.getDataCriacao());
    }

    public static ConsultaChaveResponse toConsulta(ChavePix chave) {
        Conta conta = chave.getConta();
        return new ConsultaChaveResponse(
                chave.getValor(),
                chave.getTipo(),
                conta.getId(),
                conta.getTitular().getNome(),
                Cpf.mascarar(conta.getTitular().getCpf()),
                conta.getAgencia(),
                conta.getNumero(),
                conta.getTipo());
    }
}
