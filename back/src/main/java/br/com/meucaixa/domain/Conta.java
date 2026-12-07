package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Conta bancária. É abstrata: só existem contas correntes ou poupanças, e cada
 * uma decide os pontos em que se diferencia (limite, o que pode pagar).
 *
 * O saldo não tem setter. Ele só muda por depositar, sacar, pagar, transferir
 * e aplicar, e cada um desses métodos devolve o Lancamento que registra a
 * mudança. Assim é impossível alterar o saldo sem deixar rastro no extrato.
 */
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // exigido pelo JPA
public abstract class Conta {

    public static final String AGENCIA = "0001";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String agencia;
    private String numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titular_id")
    private Cliente titular;

    private BigDecimal saldo;

    @Enumerated(EnumType.STRING)
    private StatusConta status;

    private LocalDate dataAbertura;

    // Incrementada pelo Hibernate a cada UPDATE: se duas transações alterarem a
    // mesma conta ao mesmo tempo, a segunda falha em vez de sobrescrever a primeira.
    @Version
    private Long versao;

    protected Conta(Cliente titular, long sequencial, LocalDate hoje) {
        this.titular = titular;
        this.agencia = AGENCIA;
        this.numero = formatarNumero(sequencial);
        this.saldo = BigDecimal.ZERO;
        this.status = StatusConta.ATIVA;
        this.dataAbertura = hoje;
    }

    // ---------- Pontos que cada tipo de conta define (polimorfismo) ----------

    public abstract TipoConta getTipo();

    /** Quanto a conta pode ficar negativa. Só a corrente tem limite (cheque especial). */
    public BigDecimal getLimite() {
        return BigDecimal.ZERO;
    }

    /** Por padrão a conta não tem limite para alterar; a corrente sobrescreve. */
    public void alterarLimite(BigDecimal novoLimite) {
        throw new RegraNegocioException("Conta " + getTipo() + " não tem limite de cheque especial");
    }

    /** Gancho para as regras de pagamento de cada tipo de conta (a poupança não paga contas). */
    protected void validarPagamento() {
    }

    // ---------- Consultas ----------

    /** Saldo + limite: quanto ainda pode sair da conta. */
    public BigDecimal saldoDisponivel() {
        return saldo.add(getLimite());
    }

    public boolean isAtiva() {
        return status == StatusConta.ATIVA;
    }

    public boolean mesmoTitular(Conta outra) {
        return titular.mesmoQue(outra.getTitular());
    }

    public boolean mesmaConta(Conta outra) {
        return this == outra || (id != null && Objects.equals(id, outra.getId()));
    }

    /** "0001 / 100001-5" */
    public String agenciaENumero() {
        return agencia + " / " + numero;
    }

    // ---------- Operações ----------

    public Lancamento depositar(BigDecimal valor, String descricao, LocalDateTime agora) {
        String texto = descricao == null || descricao.isBlank() ? "Depósito" : descricao.trim();
        return creditar(TipoLancamento.DEPOSITO, valor, texto, Categoria.RECEITA, null, novoCodigo(), agora);
    }

    public Lancamento sacar(BigDecimal valor, LocalDateTime agora) {
        return debitar(TipoLancamento.SAQUE, valor, "Saque", Categoria.OUTROS, null, novoCodigo(), agora);
    }

    /** Pagamento de uma conta ou compra no débito, já classificado numa categoria de despesa. */
    public Lancamento pagar(String descricao, BigDecimal valor, Categoria categoria, LocalDateTime agora) {
        validarPagamento();
        exigirCategoriaDeDespesa(categoria);
        return debitar(TipoLancamento.PAGAMENTO, valor, descricao.trim(), categoria, null, novoCodigo(), agora);
    }

    /**
     * Move o dinheiro desta conta para o destino. Entre contas do mesmo titular
     * a categoria é sempre TRANSFERENCIA (não é gasto). Para outra pessoa, o
     * débito usa a categoria de despesa informada (padrão OUTROS) e, do outro
     * lado, o crédito entra como RECEITA.
     */
    public Transferencia transferirPara(Conta destino, BigDecimal valor, MeioTransferencia meio,
                                        String descricao, Categoria categoria, LocalDateTime agora) {
        if (mesmaConta(destino)) {
            throw new RegraNegocioException("A conta de origem e a de destino são a mesma");
        }
        if (!destino.isAtiva()) {
            throw new RegraNegocioException("A conta de destino está encerrada");
        }

        boolean mesmoTitular = mesmoTitular(destino);
        Categoria categoriaDebito = mesmoTitular ? Categoria.TRANSFERENCIA
                : categoria == null ? Categoria.OUTROS : categoria;
        Categoria categoriaCredito = mesmoTitular ? Categoria.TRANSFERENCIA : Categoria.RECEITA;
        if (!mesmoTitular) {
            exigirCategoriaDeDespesa(categoriaDebito);
        }

        String complemento = descricao == null || descricao.isBlank() ? "" : " · " + descricao.trim();
        String codigo = novoCodigo();

        Lancamento debito = debitar(meio.getEnvio(), valor, meio.getTextoEnvio() + complemento,
                categoriaDebito, destino.getTitular().getNome(), codigo, agora);
        Lancamento credito = destino.creditar(meio.getRecebimento(), valor, meio.getTextoRecebimento() + complemento,
                categoriaCredito, titular.getNome(), codigo, agora);

        return new Transferencia(meio, debito, credito);
    }

    /** Tira o dinheiro da conta e cria o investimento (o rendimento começa a contar hoje). */
    public Aplicacao aplicar(ProdutoInvestimento produto, BigDecimal valor, LocalDateTime agora) {
        String codigo = novoCodigo();
        Investimento investimento = new Investimento(this, produto, valor, agora.toLocalDate(), codigo);
        Lancamento debito = debitar(TipoLancamento.APLICACAO, valor, "Aplicação em " + produto.getNome(),
                Categoria.INVESTIMENTO, null, codigo, agora);
        return new Aplicacao(investimento, debito);
    }

    /**
     * Encerra a conta. Precisa estar zerada: nem saldo para sacar, nem dívida
     * no cheque especial. (Investimentos ativos são conferidos no service.)
     */
    public void encerrar() {
        exigirAtiva();
        if (saldo.signum() != 0) {
            throw new RegraNegocioException(
                    "A conta precisa estar com saldo zero para ser encerrada (saldo atual: " + Reais.formatar(saldo) + ")");
        }
        this.status = StatusConta.ENCERRADA;
    }

    // ---------- Movimentação do saldo ----------
    // Visibilidade de pacote: só as operações acima (e Investimento) mexem no saldo.

    Lancamento debitar(TipoLancamento tipo, BigDecimal valor, String descricao, Categoria categoria,
                       String contraparte, String codigo, LocalDateTime agora) {
        exigirAtiva();
        exigirValorPositivo(valor);
        if (valor.compareTo(saldoDisponivel()) > 0) {
            throw new RegraNegocioException("Saldo insuficiente. Disponível: " + Reais.formatar(saldoDisponivel()));
        }
        this.saldo = saldo.subtract(valor);
        return new Lancamento(this, tipo, valor, saldo, descricao, categoria, contraparte, codigo, agora);
    }

    Lancamento creditar(TipoLancamento tipo, BigDecimal valor, String descricao, Categoria categoria,
                        String contraparte, String codigo, LocalDateTime agora) {
        exigirAtiva();
        exigirValorPositivo(valor);
        this.saldo = saldo.add(valor);
        return new Lancamento(this, tipo, valor, saldo, descricao, categoria, contraparte, codigo, agora);
    }

    void exigirAtiva() {
        if (!isAtiva()) {
            throw new RegraNegocioException("A conta " + numero + " está encerrada");
        }
    }

    private static void exigirValorPositivo(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0) {
            throw new RegraNegocioException("O valor deve ser maior que zero");
        }
        if (valor.stripTrailingZeros().scale() > 2) {
            throw new RegraNegocioException("O valor deve ter no máximo 2 casas decimais");
        }
    }

    private static void exigirCategoriaDeDespesa(Categoria categoria) {
        if (categoria == null || !categoria.isDespesa()) {
            throw new RegraNegocioException("Escolha uma categoria de despesa: " + Categoria.despesas());
        }
    }

    private static String novoCodigo() {
        return UUID.randomUUID().toString();
    }

    /** 100001 -> "100001-5": dígito verificador módulo 11 (resto 10 vira 0). */
    static String formatarNumero(long sequencial) {
        String base = String.valueOf(sequencial);
        int soma = 0;
        int peso = 2;
        for (int i = base.length() - 1; i >= 0; i--) {
            soma += (base.charAt(i) - '0') * peso;
            peso = peso == 9 ? 2 : peso + 1;
        }
        int digito = 11 - (soma % 11);
        return base + "-" + (digito >= 10 ? 0 : digito);
    }
}
