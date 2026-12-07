package br.com.meucaixa.api;

import br.com.meucaixa.config.RelogioDeTeste;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração: sobem a aplicação inteira com o banco H2 em memória
 * (perfil "h2"), aplicam as migrations do Flyway, criam os dados iniciais e
 * chamam a API via HTTP simulado (MockMvc). Nada é mock aqui.
 *
 * O relógio é fixo (RelogioDeTeste): "agora" é 10/11/2026 às 14h.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Import(RelogioDeTeste.class)
class MeuCaixaApiTest {

    // Gera CPFs e e-mails únicos, já que o banco é compartilhado entre os testes.
    private static final AtomicLong SEQUENCIA = new AtomicLong(200_000_000 + System.nanoTime() % 100_000_000);

    @Autowired
    private MockMvc mockMvc;

    @Test
    void clienteNovoAbreContaRecebePixEVeNoExtrato() throws Exception {
        long clienteId = cadastrarCliente("Diego Lima");
        long contaId = abrirConta(clienteId, "CORRENTE", "200.00");

        enviar(post("/contas/{id}/depositos", contaId), """
                {"valor": 500.00, "descricao": "Primeiro depósito"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldoApos").value(500.0));

        String chave = "diego" + SEQUENCIA.incrementAndGet() + "@email.com";
        enviar(post("/pix/chaves"), """
                {"contaId": %d, "tipo": "EMAIL", "valor": "%s"}
                """.formatted(contaId, chave.toUpperCase()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valor").value(chave));

        // Antes de enviar, a Ana confere para quem vai o Pix.
        mockMvc.perform(get("/pix/chaves/consulta").param("chave", chave))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titularNome").value("Diego Lima"))
                .andExpect(jsonPath("$.titularCpf", containsString("***.")));

        long contaDaAna = contaDoTipo(idDoCliente("ana@email.com"), "CORRENTE");
        enviar(post("/pix"), """
                {"contaOrigemId": %d, "chave": "%s", "valor": 80.50, "descricao": "Jantar", "categoria": "ALIMENTACAO"}
                """.formatted(contaDaAna, chave))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.meio").value("PIX"))
                .andExpect(jsonPath("$.destinoNome").value("Diego Lima"))
                .andExpect(jsonPath("$.categoria").value("ALIMENTACAO"));

        mockMvc.perform(get("/contas/{id}/extrato", contaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conta.saldo").value(580.5))
                .andExpect(jsonPath("$.totalEntradas").value(580.5))
                .andExpect(jsonPath("$.lancamentos", hasSize(2)))
                .andExpect(jsonPath("$.lancamentos[0].tipo").value("PIX_RECEBIDO"))
                .andExpect(jsonPath("$.lancamentos[0].categoria").value("RECEITA"))
                .andExpect(jsonPath("$.lancamentos[0].contraparte").value("Ana Souza"));

        // O cheque especial deixa sacar além do saldo, até o limite.
        enviar(post("/contas/{id}/saques", contaId), "{\"valor\": 780.50}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldoApos").value(-200.0));
        enviar(post("/contas/{id}/saques", contaId), "{\"valor\": 0.01}")
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.mensagem", containsString("Saldo insuficiente")));
    }

    @Test
    void transferenciaEntreContasDoMesmoTitularNaoContaComoGasto() throws Exception {
        long ana = idDoCliente("ana@email.com");
        long corrente = contaDoTipo(ana, "CORRENTE");
        String numeroPoupanca = JsonPath.read(corpo(get("/contas/{id}", contaDoTipo(ana, "POUPANCA"))), "$.numero");

        Number gastosAntes = JsonPath.read(corpo(get("/clientes/{id}/gastos", ana)), "$.total");

        enviar(post("/transferencias"), """
                {"contaOrigemId": %d, "agencia": "0001", "numero": "%s", "valor": 100.00, "categoria": "LAZER"}
                """.formatted(corrente, numeroPoupanca))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoria").value("TRANSFERENCIA"));

        mockMvc.perform(get("/clientes/{id}/gastos", ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mes").value("2026-11"))
                .andExpect(jsonPath("$.total").value(gastosAntes.doubleValue()));
    }

    @Test
    void painelDoClienteTrazSeisMesesDeFluxoEGastosPorCategoria() throws Exception {
        long ana = idDoCliente("ana@email.com");

        String resumo = corpo(get("/clientes/{id}/resumo", ana));

        assertThat(JsonPath.<List<Object>>read(resumo, "$.fluxoMensal")).hasSize(6);
        assertThat(JsonPath.<String>read(resumo, "$.fluxoMensal[5].mes")).isEqualTo("2026-11");
        assertThat(JsonPath.<List<Object>>read(resumo, "$.contas")).hasSize(2);
        assertThat(JsonPath.<List<Object>>read(resumo, "$.ultimosLancamentos")).hasSize(8);

        List<Number> percentuais = JsonPath.read(resumo, "$.gastosDoMes[*].percentual");
        double soma = percentuais.stream().mapToDouble(Number::doubleValue).sum();
        assertThat(soma).isBetween(99.5, 100.5);
    }

    @Test
    void investimentoAplicaRendeEResgata() throws Exception {
        long ana = idDoCliente("ana@email.com");
        long corrente = contaDoTipo(ana, "CORRENTE");

        String aplicado = enviar(post("/investimentos"), """
                {"contaId": %d, "produto": "CDB_LIQUIDEZ_DIARIA", "valor": 1000.00}
                """.formatted(corrente))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.rendimentoBruto").value(0))
                .andReturn().getResponse().getContentAsString();
        long investimentoId = ((Number) JsonPath.read(aplicado, "$.id")).longValue();

        mockMvc.perform(patch("/investimentos/{id}/resgatar", investimentoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESGATADO"))
                .andExpect(jsonPath("$.valorLiquido").value(1000.0));

        // A LCI dos dados iniciais foi aplicada há 45 dias: ainda está na carência de 90.
        String investimentos = corpo(get("/investimentos").param("clienteId", String.valueOf(ana))
                .param("status", "ATIVO"));
        List<Number> lcis = JsonPath.read(investimentos, "$[?(@.produto == 'LCI_90')].id");
        mockMvc.perform(patch("/investimentos/{id}/resgatar", lcis.get(0).longValue()))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.mensagem", containsString("carência")));

        mockMvc.perform(get("/investimentos/simulacao")
                        .param("produto", "CDB_LIQUIDEZ_DIARIA").param("valor", "1000").param("dias", "365"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorLiquido").value(1094.88));
    }

    @Test
    void errosSaoPadronizadosComOStatusCerto() throws Exception {
        enviar(post("/clientes"), """
                {"nome": "", "cpf": "123.456.789-00", "email": "x"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem", containsString("CPF inválido")))
                .andExpect(jsonPath("$.mensagem", containsString("nome é obrigatório")));

        enviar(post("/clientes"), """
                {"nome": "Outra Ana", "cpf": "529.982.247-25", "email": "outra@email.com"}
                """)
                .andExpect(status().isConflict());

        mockMvc.perform(get("/contas/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Conta não encontrada"));

        long poupanca = contaDoTipo(idDoCliente("ana@email.com"), "POUPANCA");
        enviar(post("/contas/{id}/pagamentos", poupanca), """
                {"descricao": "Luz", "valor": 10.00, "categoria": "CONTAS"}
                """)
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.mensagem", containsString("poupança não faz pagamentos")));

        enviar(post("/contas"), "{\"clienteId\": 1, \"tipo\": \"INVESTIMENTO\"}")
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/clientes/1/gastos").param("mes", "novembro"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Dez saques de R$ 20 ao mesmo tempo numa conta com R$ 100: a trava
     * pessimista faz um esperar o outro, então exatamente cinco passam e o saldo
     * termina em zero (sem a trava, dois saques poderiam ler o mesmo saldo).
     */
    @Test
    void saquesSimultaneosNaoDeixamOSaldoFicarNegativo() throws Exception {
        long contaId = abrirConta(cadastrarCliente("Elisa Prado"), "POUPANCA", null);
        enviar(post("/contas/{id}/depositos", contaId), "{\"valor\": 100.00}").andExpect(status().isCreated());

        List<Callable<Integer>> saques = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            saques.add(() -> enviar(post("/contas/{id}/saques", contaId), "{\"valor\": 20.00}")
                    .andReturn().getResponse().getStatus());
        }

        ExecutorService executor = Executors.newFixedThreadPool(10);
        List<Integer> respostas = new ArrayList<>();
        for (Future<Integer> resposta : executor.invokeAll(saques)) {
            respostas.add(resposta.get());
        }
        executor.shutdown();

        assertThat(respostas).filteredOn(codigo -> codigo == 201).hasSize(5);
        assertThat(respostas).filteredOn(codigo -> codigo == 422).hasSize(5);
        mockMvc.perform(get("/contas/{id}", contaId)).andExpect(jsonPath("$.saldo").value(0));
    }

    // ---------- Ajudantes ----------

    private long cadastrarCliente(String nome) throws Exception {
        long numero = SEQUENCIA.incrementAndGet();
        String cpf = cpfValido(String.valueOf(numero).substring(0, 9));
        String json = """
                {"nome": "%s", "cpf": "%s", "email": "cliente%d@email.com"}
                """.formatted(nome, cpf, numero);
        return id(enviar(post("/clientes"), json).andExpect(status().isCreated()));
    }

    private long abrirConta(long clienteId, String tipo, String limite) throws Exception {
        String json = """
                {"clienteId": %d, "tipo": "%s", "limite": %s}
                """.formatted(clienteId, tipo, limite);
        return id(enviar(post("/contas"), json).andExpect(status().isCreated()));
    }

    private long idDoCliente(String email) throws Exception {
        List<Number> ids = JsonPath.read(corpo(get("/clientes")), "$[?(@.email == '" + email + "')].id");
        return ids.get(0).longValue();
    }

    private long contaDoTipo(long clienteId, String tipo) throws Exception {
        String contas = corpo(get("/contas").param("clienteId", String.valueOf(clienteId)));
        List<Number> ids = JsonPath.read(contas, "$[?(@.tipo == '" + tipo + "' && @.status == 'ATIVA')].id");
        return ids.get(0).longValue();
    }

    private ResultActions enviar(MockHttpServletRequestBuilder requisicao,
                                 String json) throws Exception {
        return mockMvc.perform(requisicao.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String corpo(MockHttpServletRequestBuilder requisicao)
            throws Exception {
        return mockMvc.perform(requisicao).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static long id(ResultActions resultado) throws Exception {
        String json = resultado.andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    /** Completa 9 dígitos com os dois verificadores. */
    private static String cpfValido(String nove) {
        String cpf = nove;
        for (int tamanho = 9; tamanho <= 10; tamanho++) {
            int soma = 0;
            for (int i = 0; i < tamanho; i++) {
                soma += (cpf.charAt(i) - '0') * (tamanho + 1 - i);
            }
            int resto = soma % 11;
            cpf += resto < 2 ? 0 : 11 - resto;
        }
        return cpf;
    }
}
