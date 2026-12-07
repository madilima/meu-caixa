package br.com.meucaixa.service;

import br.com.meucaixa.controller.request.IncluirClienteRequest;
import br.com.meucaixa.controller.response.ClienteResponse;
import br.com.meucaixa.domain.Cliente;
import br.com.meucaixa.exception.ConflitoException;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.mapper.ClienteMapper;
import br.com.meucaixa.repository.ClienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final Clock clock;

    @Transactional
    public ClienteResponse incluir(IncluirClienteRequest request) {
        Cliente cliente = new Cliente(request.nome(), request.cpf(), request.email(), LocalDate.now(clock));

        if (clienteRepository.existsByCpf(cliente.getCpf())) {
            throw new ConflitoException("Já existe um cliente com este CPF");
        }
        if (clienteRepository.existsByEmail(cliente.getEmail())) {
            throw new ConflitoException("Já existe um cliente com o e-mail " + cliente.getEmail());
        }

        return ClienteMapper.toResponse(clienteRepository.save(cliente));
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar() {
        return clienteRepository.findAllByOrderByNomeAsc().stream()
                .map(ClienteMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse detalhar(Long id) {
        return ClienteMapper.toResponse(buscar(id));
    }

    Cliente buscar(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado"));
    }
}
