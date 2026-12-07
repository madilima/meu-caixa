package br.com.meucaixa.controller.response;

import java.time.LocalDate;

public record ClienteResponse(Long id, String nome, String cpf, String email, LocalDate dataCadastro) {
}
