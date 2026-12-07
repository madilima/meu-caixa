package br.com.meucaixa.controller;

import br.com.meucaixa.controller.request.CadastrarChaveRequest;
import br.com.meucaixa.controller.request.PixRequest;
import br.com.meucaixa.controller.response.ChavePixResponse;
import br.com.meucaixa.controller.response.ComprovanteResponse;
import br.com.meucaixa.controller.response.ConsultaChaveResponse;
import br.com.meucaixa.service.PixService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/pix")
@RequiredArgsConstructor
public class PixController {

    private final PixService pixService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComprovanteResponse enviar(@Valid @RequestBody PixRequest request) {
        return pixService.enviar(request);
    }

    @GetMapping("/chaves")
    public List<ChavePixResponse> listarChaves(@RequestParam(required = false) Long clienteId) {
        return pixService.listarChaves(clienteId);
    }

    @PostMapping("/chaves")
    @ResponseStatus(HttpStatus.CREATED)
    public ChavePixResponse cadastrarChave(@Valid @RequestBody CadastrarChaveRequest request) {
        return pixService.cadastrarChave(request);
    }

    @DeleteMapping("/chaves/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirChave(@PathVariable Long id) {
        pixService.excluirChave(id);
    }

    /** GET /pix/chaves/consulta?chave=bruno@email.com — para quem vai o Pix, antes de confirmar. */
    @GetMapping("/chaves/consulta")
    public ConsultaChaveResponse consultar(@RequestParam String chave) {
        return pixService.consultar(chave);
    }
}
