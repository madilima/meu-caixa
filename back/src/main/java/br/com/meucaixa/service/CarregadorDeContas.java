package br.com.meucaixa.service;

import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.exception.RegraNegocioException;
import br.com.meucaixa.repository.ContaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Carrega contas já travadas para alteração (SELECT ... FOR UPDATE).
 *
 * Numa transferência, as duas contas são travadas sempre na mesma ordem (do
 * menor id para o maior). Se A transfere para B enquanto B transfere para A,
 * as duas operações tentam travar primeiro a mesma conta e uma espera a outra,
 * em vez de cada uma segurar uma conta e esperar a outra para sempre (deadlock).
 */
@Component
@RequiredArgsConstructor
public class CarregadorDeContas {

    private final ContaRepository contaRepository;

    public record Par(Conta origem, Conta destino) {
    }

    public Conta travar(Long id) {
        return contaRepository.buscarParaAtualizar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada"));
    }

    public Par travarPar(Long origemId, Long destinoId) {
        if (origemId.equals(destinoId)) {
            throw new RegraNegocioException("A conta de origem e a de destino são a mesma");
        }
        if (origemId < destinoId) {
            Conta origem = travar(origemId);
            return new Par(origem, travar(destinoId));
        }
        Conta destino = travar(destinoId);
        return new Par(travar(origemId), destino);
    }
}
