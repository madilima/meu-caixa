package br.com.meucaixa.config;

import br.com.meucaixa.domain.Aplicacao;
import br.com.meucaixa.domain.Categoria;
import br.com.meucaixa.domain.ChavePix;
import br.com.meucaixa.domain.Cliente;
import br.com.meucaixa.domain.Conta;
import br.com.meucaixa.domain.ContaCorrente;
import br.com.meucaixa.domain.ContaPoupanca;
import br.com.meucaixa.domain.Investimento;
import br.com.meucaixa.domain.Lancamento;
import br.com.meucaixa.domain.MeioTransferencia;
import br.com.meucaixa.domain.ProdutoInvestimento;
import br.com.meucaixa.domain.TipoChavePix;
import br.com.meucaixa.domain.Transferencia;
import br.com.meucaixa.repository.ChavePixRepository;
import br.com.meucaixa.repository.ClienteRepository;
import br.com.meucaixa.repository.ContaRepository;
import br.com.meucaixa.repository.InvestimentoRepository;
import br.com.meucaixa.repository.LancamentoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

/**
 * Dados de exemplo, criados na primeira subida (banco sem clientes).
 *
 * Em vez de INSERTs com saldos escritos à mão, as movimentações passam pelos
 * mesmos métodos do domínio que a API usa (depositar, pagar, transferirPara,
 * aplicar, resgatar). Assim o saldo de cada conta sempre bate com o extrato.
 *
 * As datas são relativas ao dia em que o banco é criado: sempre existem seis
 * meses de histórico para os gráficos, um investimento em carência e uma conta
 * no cheque especial. Os valores variam com uma semente fixa, então são os
 * mesmos a cada banco novo criado no mesmo dia.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.dados-iniciais", havingValue = "true")
@RequiredArgsConstructor
public class DadosIniciais implements ApplicationRunner {

    private final ClienteRepository clienteRepository;
    private final ContaRepository contaRepository;
    private final LancamentoRepository lancamentoRepository;
    private final ChavePixRepository chavePixRepository;
    private final InvestimentoRepository investimentoRepository;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    private final Random aleatorio = new Random(42);
    private final List<Evento> eventos = new ArrayList<>();
    private final List<Lancamento> lancamentos = new ArrayList<>();

    /** Uma movimentação agendada: quando acontece e o que faz (devolve os lançamentos gerados). */
    private record Evento(LocalDateTime quando, Function<LocalDateTime, List<Lancamento>> acao) {
    }

    @Override
    public void run(ApplicationArguments args) {
        if (clienteRepository.count() > 0) {
            return;
        }
        transactionTemplate.executeWithoutResult(status -> criar());
    }

    private void criar() {
        LocalDateTime agora = LocalDateTime.now(clock);
        YearMonth mesAtual = YearMonth.from(agora);
        // Os gráficos mostram os últimos 6 meses. Contas e saldos de abertura ficam na véspera
        // desse período, para o dinheiro "trazido de outro banco" não aparecer como receita.
        LocalDate inicio = mesAtual.minusMonths(5).atDay(1);
        LocalDate diaAbertura = inicio.minusDays(1);

        Cliente ana = clienteRepository.save(new Cliente("Ana Souza", "529.982.247-25", "ana@email.com", diaAbertura));
        Cliente bruno = clienteRepository.save(new Cliente("Bruno Carvalho", "111.444.777-35", "bruno@email.com", diaAbertura));
        Cliente carla = clienteRepository.save(new Cliente("Carla Mendes", "390.533.447-05", "carla@email.com", diaAbertura));

        Conta anaCorrente = contaRepository.save(
                new ContaCorrente(ana, contaRepository.proximoNumero(), new BigDecimal("1500.00"), diaAbertura));
        Conta anaPoupanca = contaRepository.save(new ContaPoupanca(ana, contaRepository.proximoNumero(), diaAbertura));
        Conta brunoCorrente = contaRepository.save(
                new ContaCorrente(bruno, contaRepository.proximoNumero(), new BigDecimal("800.00"), diaAbertura));
        Conta carlaPoupanca = contaRepository.save(new ContaPoupanca(carla, contaRepository.proximoNumero(), diaAbertura));

        LocalDateTime abertura = diaAbertura.atTime(9, 0);
        chavePixRepository.save(new ChavePix(anaCorrente, TipoChavePix.CPF, ana.getCpf(), abertura));
        chavePixRepository.save(new ChavePix(anaCorrente, TipoChavePix.EMAIL, "ana@email.com", abertura));
        chavePixRepository.save(new ChavePix(brunoCorrente, TipoChavePix.EMAIL, "bruno@email.com", abertura));
        chavePixRepository.save(new ChavePix(brunoCorrente, TipoChavePix.TELEFONE, "(51) 98888-7777", abertura));
        chavePixRepository.save(new ChavePix(carlaPoupanca, TipoChavePix.EMAIL, "carla@email.com", abertura));

        // Saldos de abertura.
        agendar(abertura, t -> List.of(anaCorrente.depositar(dinheiro(6000), "Saldo trazido de outro banco", t)));
        agendar(abertura, t -> List.of(anaPoupanca.depositar(dinheiro(8000), "Saldo trazido de outro banco", t)));
        agendar(abertura, t -> List.of(brunoCorrente.depositar(dinheiro(350), "Depósito inicial", t)));
        agendar(abertura, t -> List.of(carlaPoupanca.depositar(dinheiro(900), "Depósito inicial", t)));

        for (YearMonth mes = YearMonth.from(inicio); !mes.isAfter(mesAtual); mes = mes.plusMonths(1)) {
            rotinaDaAna(mes, anaCorrente, anaPoupanca, brunoCorrente);
            rotinaDoBruno(mes, brunoCorrente, anaCorrente);
            rotinaDaCarla(mes, carlaPoupanca, brunoCorrente);
        }

        // Bruno comprou um notebook acima do que tinha: termina usando R$ 320 do cheque especial.
        agendar(agora.minusDays(2).with(LocalTime.of(16, 40)), t -> {
            BigDecimal valor = brunoCorrente.getSaldo().add(dinheiro(320));
            return valor.signum() > 0
                    ? List.of(brunoCorrente.pagar("Notebook novo", valor, Categoria.COMPRAS, t))
                    : List.of();
        });

        // Investimentos da Ana: um Tesouro já resgatado, um CDB rendendo e uma LCI ainda em carência.
        List<Investimento> investimentos = new ArrayList<>();
        agendar(inicio.plusDays(2).atTime(11, 0), t -> {
            Aplicacao tesouro = anaPoupanca.aplicar(ProdutoInvestimento.TESOURO_SELIC, dinheiro(2000), t);
            investimentos.add(tesouro.investimento());
            return List.of(tesouro.debito());
        });
        agendar(agora.minusDays(20).with(LocalTime.of(10, 15)),
                t -> List.of(investimentos.get(0).resgatar(t)));
        agendar(inicio.plusDays(25).atTime(14, 30), t -> {
            Aplicacao cdb = anaCorrente.aplicar(ProdutoInvestimento.CDB_LIQUIDEZ_DIARIA, dinheiro(5000), t);
            investimentos.add(cdb.investimento());
            return List.of(cdb.debito());
        });
        agendar(agora.minusDays(45).with(LocalTime.of(9, 50)), t -> {
            Aplicacao lci = anaPoupanca.aplicar(ProdutoInvestimento.LCI_90, dinheiro(3000), t);
            investimentos.add(lci.investimento());
            return List.of(lci.debito());
        });

        // Executa tudo em ordem cronológica, como se tivesse acontecido de verdade.
        eventos.stream()
                .filter(evento -> evento.quando().isBefore(agora))
                .sorted(Comparator.comparing(Evento::quando))
                .forEach(evento -> lancamentos.addAll(evento.acao().apply(evento.quando())));

        lancamentoRepository.saveAll(lancamentos);
        investimentoRepository.saveAll(investimentos);
        log.info("Dados iniciais criados: 3 clientes, 4 contas, {} lançamentos e {} investimentos",
                lancamentos.size(), investimentos.size());
    }

    private void rotinaDaAna(YearMonth mes, Conta corrente, Conta poupanca, Conta bruno) {
        agendar(mes, 5, 8, 30, t -> List.of(corrente.depositar(dinheiro(7200), "Salário - Estúdio Norte", t)));
        agendar(mes, 6, 9, 0, t -> transferir(corrente, poupanca, dinheiro(1000), MeioTransferencia.TRANSFERENCIA,
                "Reserva do mês", null, t));
        agendar(mes, 8, 10, 0, t -> pagar(corrente, "Aluguel + condomínio", dinheiro(1950), Categoria.MORADIA, t));
        agendar(mes, 7, 7, 15, t -> pagar(corrente, "Academia", new BigDecimal("109.90"), Categoria.SAUDE, t));
        agendar(mes, 10, 19, 0, t -> pagar(corrente, "Curso de inglês", dinheiro(390), Categoria.EDUCACAO, t));
        agendar(mes, 11, 12, 0, t -> pagar(corrente, "Streaming", new BigDecimal("55.90"), Categoria.LAZER, t));
        agendar(mes, 12, 9, 40, t -> pagar(corrente, "Conta de luz", entre(150, 240), Categoria.CONTAS, t));
        agendar(mes, 15, 9, 45, t -> pagar(corrente, "Internet e celular", new BigDecimal("179.80"), Categoria.CONTAS, t));
        agendar(mes, 14, 18, 20, t -> pagar(corrente, "Posto de combustível", entre(180, 260), Categoria.TRANSPORTE, t));
        agendar(mes, 18, 17, 10, t -> pagar(corrente, "Farmácia", entre(45, 150), Categoria.SAUDE, t));
        agendar(mes, 21, 20, 0, t -> pagar(corrente, "Cinema e jantar", entre(90, 260), Categoria.LAZER, t));
        agendar(mes, 25, 15, 0, t -> pagar(corrente, "Loja de departamento", entre(120, 650), Categoria.COMPRAS, t));
        for (int dia : new int[]{3, 10, 17, 24}) {
            agendar(mes, dia, 11, 0, t -> pagar(corrente, "Supermercado", entre(260, 470), Categoria.ALIMENTACAO, t));
        }
        for (int dia : new int[]{6, 13, 20, 27}) {
            agendar(mes, dia, 20, 15, t -> pagar(corrente, "Delivery", entre(42, 115), Categoria.ALIMENTACAO, t));
        }
        for (int dia : new int[]{2, 9, 16, 23}) {
            agendar(mes, dia, 8, 50, t -> pagar(corrente, "Corrida por app", entre(18, 46), Categoria.TRANSPORTE, t));
        }
        agendar(mes, 22, 13, 30, t -> transferir(corrente, bruno, entre(60, 110), MeioTransferencia.PIX,
                "Rachando o almoço", Categoria.ALIMENTACAO, t));
    }

    private void rotinaDoBruno(YearMonth mes, Conta corrente, Conta ana) {
        agendar(mes, 5, 9, 10, t -> List.of(corrente.depositar(dinheiro(3100), "Salário - Oficina Criativa", t)));
        agendar(mes, 10, 10, 0, t -> pagar(corrente, "Aluguel", dinheiro(1250), Categoria.MORADIA, t));
        agendar(mes, 12, 9, 0, t -> pagar(corrente, "Faculdade", dinheiro(690), Categoria.EDUCACAO, t));
        agendar(mes, 16, 19, 0, t -> pagar(corrente, "Conta de luz e água", entre(140, 210), Categoria.CONTAS, t));
        for (int dia : new int[]{4, 19}) {
            agendar(mes, dia, 18, 30, t -> pagar(corrente, "Supermercado", entre(220, 330), Categoria.ALIMENTACAO, t));
        }
        agendar(mes, 15, 21, 0, t -> transferir(corrente, ana, dinheiro(120), MeioTransferencia.PIX,
                "Ingresso do show", Categoria.LAZER, t));
        agendar(mes, 26, 14, 0, t -> pagar(corrente, "Bar com amigos", entre(70, 160), Categoria.LAZER, t));
        agendar(mes, 9, 12, 0, t -> pagar(corrente, "Parcela do celular", new BigDecimal("189.90"), Categoria.COMPRAS, t));
        for (int dia : new int[]{8, 22}) {
            agendar(mes, dia, 7, 40, t -> pagar(corrente, "Corrida por app", entre(22, 38), Categoria.TRANSPORTE, t));
        }
    }

    private void rotinaDaCarla(YearMonth mes, Conta poupanca, Conta bruno) {
        agendar(mes, 5, 10, 0, t -> List.of(poupanca.depositar(dinheiro(1800), "Bolsa de estágio", t)));
        agendar(mes, 12, 11, 30, t -> transferir(poupanca, bruno, dinheiro(150), MeioTransferencia.PIX,
                "Aluguel da bicicleta", Categoria.TRANSPORTE, t));
        agendar(mes, 20, 16, 0, t -> List.of(poupanca.sacar(dinheiro(300), t)));
    }

    // ---------- Ajudantes ----------

    private void agendar(YearMonth mes, int dia, int hora, int minuto,
                         Function<LocalDateTime, List<Lancamento>> acao) {
        agendar(mes.atDay(Math.min(dia, mes.lengthOfMonth())).atTime(hora, minuto), acao);
    }

    private void agendar(LocalDateTime quando, Function<LocalDateTime, List<Lancamento>> acao) {
        eventos.add(new Evento(quando, acao));
    }

    /** Pagamento que só acontece se houver saldo: o exemplo nunca quebra por falta de dinheiro. */
    private static List<Lancamento> pagar(Conta conta, String descricao, BigDecimal valor, Categoria categoria,
                                          LocalDateTime quando) {
        if (valor.compareTo(conta.saldoDisponivel()) > 0) {
            return List.of();
        }
        return List.of(conta.pagar(descricao, valor, categoria, quando));
    }

    private static List<Lancamento> transferir(Conta origem, Conta destino, BigDecimal valor, MeioTransferencia meio,
                                               String descricao, Categoria categoria, LocalDateTime quando) {
        if (valor.compareTo(origem.saldoDisponivel()) > 0) {
            return List.of();
        }
        Transferencia transferencia = origem.transferirPara(destino, valor, meio, descricao, categoria, quando);
        return List.of(transferencia.debito(), transferencia.credito());
    }

    /** Valor aleatório (mas repetível, pela semente fixa) entre mínimo e máximo, em centavos. */
    private BigDecimal entre(int minimo, int maximo) {
        double valor = minimo + aleatorio.nextDouble() * (maximo - minimo);
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_EVEN);
    }

    private static BigDecimal dinheiro(int reais) {
        return BigDecimal.valueOf(reais).setScale(2, RoundingMode.UNNECESSARY);
    }
}
