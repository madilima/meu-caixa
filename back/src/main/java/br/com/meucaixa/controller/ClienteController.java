package br.com.meucaixa.controller;

import br.com.meucaixa.controller.request.IncluirClienteRequest;
import br.com.meucaixa.controller.response.ClienteResponse;
import br.com.meucaixa.controller.response.GastosResponse;
import br.com.meucaixa.controller.response.ResumoClienteResponse;
import br.com.meucaixa.service.ClienteService;
import br.com.meucaixa.service.RelatorioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService clienteService;
    private final RelatorioService relatorioService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse incluir(@Valid @RequestBody IncluirClienteRequest request) {
        return clienteService.incluir(request);
    }

    @GetMapping
    public List<ClienteResponse> listar() {
        return clienteService.listar();
    }

    @GetMapping("/{id}")
    public ClienteResponse detalhar(@PathVariable Long id) {
        return clienteService.detalhar(id);
    }

    /** Painel: saldos, patrimônio, fluxo dos últimos 6 meses, gastos do mês e últimos lançamentos. */
    @GetMapping("/{id}/resumo")
    public ResumoClienteResponse resumo(@PathVariable Long id) {
        return relatorioService.resumo(id);
    }

    /** GET /clientes/1/gastos?mes=2026-12 — sem mês, o mês atual. */
    @GetMapping("/{id}/gastos")
    public GastosResponse gastos(@PathVariable Long id,
                                 @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes) {
        return relatorioService.gastos(id, mes);
    }
}
