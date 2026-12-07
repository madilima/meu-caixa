package br.com.meucaixa.controller;

import br.com.meucaixa.controller.request.AbrirContaRequest;
import br.com.meucaixa.controller.request.AlterarLimiteRequest;
import br.com.meucaixa.controller.request.DepositoRequest;
import br.com.meucaixa.controller.request.PagamentoRequest;
import br.com.meucaixa.controller.request.SaqueRequest;
import br.com.meucaixa.controller.response.ContaResponse;
import br.com.meucaixa.controller.response.ExtratoResponse;
import br.com.meucaixa.controller.response.LancamentoResponse;
import br.com.meucaixa.service.ContaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/contas")
@RequiredArgsConstructor
public class ContaController {

    private final ContaService contaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContaResponse abrir(@Valid @RequestBody AbrirContaRequest request) {
        return contaService.abrir(request);
    }

    /** GET /contas?clienteId=1 — sem cliente, lista todas. */
    @GetMapping
    public List<ContaResponse> listar(@RequestParam(required = false) Long clienteId) {
        return contaService.listar(clienteId);
    }

    @GetMapping("/{id}")
    public ContaResponse detalhar(@PathVariable Long id) {
        return contaService.detalhar(id);
    }

    /** GET /contas/1/extrato?inicio=2026-11-01&fim=2026-11-30 — sem datas, os últimos 30 dias. */
    @GetMapping("/{id}/extrato")
    public ExtratoResponse extrato(@PathVariable Long id,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return contaService.extrato(id, inicio, fim);
    }

    @PostMapping("/{id}/depositos")
    @ResponseStatus(HttpStatus.CREATED)
    public LancamentoResponse depositar(@PathVariable Long id, @Valid @RequestBody DepositoRequest request) {
        return contaService.depositar(id, request);
    }

    @PostMapping("/{id}/saques")
    @ResponseStatus(HttpStatus.CREATED)
    public LancamentoResponse sacar(@PathVariable Long id, @Valid @RequestBody SaqueRequest request) {
        return contaService.sacar(id, request);
    }

    @PostMapping("/{id}/pagamentos")
    @ResponseStatus(HttpStatus.CREATED)
    public LancamentoResponse pagar(@PathVariable Long id, @Valid @RequestBody PagamentoRequest request) {
        return contaService.pagar(id, request);
    }

    @PatchMapping("/{id}/limite")
    public ContaResponse alterarLimite(@PathVariable Long id, @Valid @RequestBody AlterarLimiteRequest request) {
        return contaService.alterarLimite(id, request.limite());
    }

    @PatchMapping("/{id}/encerrar")
    public ContaResponse encerrar(@PathVariable Long id) {
        return contaService.encerrar(id);
    }
}
