package br.com.meucaixa.controller;

import br.com.meucaixa.controller.request.TransferenciaRequest;
import br.com.meucaixa.controller.response.ComprovanteResponse;
import br.com.meucaixa.service.ContaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transferencias")
@RequiredArgsConstructor
public class TransferenciaController {

    private final ContaService contaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComprovanteResponse transferir(@Valid @RequestBody TransferenciaRequest request) {
        return contaService.transferir(request);
    }
}
