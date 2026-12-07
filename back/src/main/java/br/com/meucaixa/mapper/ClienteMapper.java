package br.com.meucaixa.mapper;

import br.com.meucaixa.controller.response.ClienteResponse;
import br.com.meucaixa.domain.Cliente;

public final class ClienteMapper {

    private ClienteMapper() {
    }

    public static ClienteResponse toResponse(Cliente cliente) {
        return new ClienteResponse(cliente.getId(), cliente.getNome(), cliente.getCpf(), cliente.getEmail(),
                cliente.getDataCadastro());
    }
}
