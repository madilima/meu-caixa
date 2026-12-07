package br.com.meucaixa.controller;

import br.com.meucaixa.controller.request.SaqueRequest;
import br.com.meucaixa.controller.response.LancamentoResponse;
import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.Natureza;
import br.com.meucaixa.domain.TipoLancamento;
import br.com.meucaixa.exception.RegraNegocioException;
import br.com.meucaixa.service.ContaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de "fatia" da camada web: sobe só o controller, a validação e o
 * ErroHandler (sem banco). O service é um mock do Mockito registrado no
 * contexto do Spring com @MockitoBean.
 */
@WebMvcTest(ContaController.class)
class ContaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContaService contaService;

    @Test
    void saqueValidoChamaOServiceEDevolve201() throws Exception {
        when(contaService.sacar(eq(1L), any(SaqueRequest.class))).thenReturn(new LancamentoResponse(
                10L, 1L, "100001-2", TipoLancamento.SAQUE, Natureza.DEBITO, new BigDecimal("50.00"),
                new BigDecimal("150.00"), LocalDateTime.of(2026, 11, 10, 14, 0), "Saque", Categoria.OUTROS,
                null, "codigo"));

        mockMvc.perform(post("/contas/1/saques").contentType(MediaType.APPLICATION_JSON).content("{\"valor\": 50.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("SAQUE"))
                .andExpect(jsonPath("$.saldoApos").value(150.0));

        verify(contaService).sacar(1L, new SaqueRequest(new BigDecimal("50.00")));
    }

    @Test
    void valorInvalidoVolta400SemChegarAoService() throws Exception {
        mockMvc.perform(post("/contas/1/saques").contentType(MediaType.APPLICATION_JSON).content("{\"valor\": -5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O valor deve ser maior que zero"));

        verifyNoInteractions(contaService);
    }

    @Test
    void regraDeNegocioDoServiceVira422() throws Exception {
        when(contaService.sacar(eq(1L), any())).thenThrow(new RegraNegocioException("Saldo insuficiente"));

        mockMvc.perform(post("/contas/1/saques").contentType(MediaType.APPLICATION_JSON).content("{\"valor\": 10}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.mensagem", containsString("Saldo insuficiente")));
    }
}
