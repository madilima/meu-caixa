package br.com.meucaixa.controller;

import br.com.meucaixa.controller.request.AplicarRequest;
import br.com.meucaixa.controller.response.InvestimentoResponse;
import br.com.meucaixa.controller.response.ProdutoResponse;
import br.com.meucaixa.controller.response.SimulacaoResponse;
import br.com.meucaixa.domain.ProdutoInvestimento;
import br.com.meucaixa.domain.StatusInvestimento;
import br.com.meucaixa.service.InvestimentoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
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

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/investimentos")
@RequiredArgsConstructor
public class InvestimentoController {

    private final InvestimentoService investimentoService;

    @GetMapping("/produtos")
    public List<ProdutoResponse> produtos() {
        return investimentoService.produtos();
    }

    /** GET /investimentos/simulacao?produto=CDB_LIQUIDEZ_DIARIA&valor=1000&dias=365 */
    @GetMapping("/simulacao")
    public SimulacaoResponse simular(
            @RequestParam ProdutoInvestimento produto,
            @RequestParam @Positive(message = "O valor deve ser maior que zero") BigDecimal valor,
            @RequestParam @Min(value = 1, message = "O prazo deve ser de pelo menos 1 dia")
            @Max(value = 3650, message = "O prazo deve ser de no máximo 3650 dias") int dias) {
        return investimentoService.simular(produto, valor, dias);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvestimentoResponse aplicar(@Valid @RequestBody AplicarRequest request) {
        return investimentoService.aplicar(request);
    }

    /** GET /investimentos?clienteId=1&status=ATIVO — filtros opcionais. */
    @GetMapping
    public List<InvestimentoResponse> listar(@RequestParam(required = false) Long clienteId,
                                             @RequestParam(required = false) StatusInvestimento status) {
        return investimentoService.listar(clienteId, status);
    }

    @PatchMapping("/{id}/resgatar")
    public InvestimentoResponse resgatar(@PathVariable Long id) {
        return investimentoService.resgatar(id);
    }
}
