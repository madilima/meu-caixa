package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Dinheiro aplicado num produto. O rendimento não é gravado enquanto o
 * investimento está ativo: ele depende da data e é calculado a cada consulta.
 * No resgate, rendimento e imposto "congelam" e ficam registrados.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Investimento {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_id")
    private Conta conta;

    @Enumerated(EnumType.STRING)
    private ProdutoInvestimento produto;

    private BigDecimal valorAplicado;
    private LocalDate dataAplicacao;

    @Enumerated(EnumType.STRING)
    private StatusInvestimento status;

    private LocalDate dataResgate;
    private BigDecimal rendimentoResgate;
    private BigDecimal impostoResgate;
    private BigDecimal valorResgatado;

    private String codigoOperacao;

    // Visibilidade de pacote: investimentos só nascem por Conta.aplicar, que também debita a conta.
    Investimento(Conta conta, ProdutoInvestimento produto, BigDecimal valor, LocalDate hoje, String codigo) {
        if (valor == null || valor.compareTo(produto.getValorMinimo()) < 0) {
            throw new RegraNegocioException(
                    "O valor mínimo para " + produto.getNome() + " é " + Reais.formatar(produto.getValorMinimo()));
        }
        this.conta = conta;
        this.produto = produto;
        this.valorAplicado = valor;
        this.dataAplicacao = hoje;
        this.status = StatusInvestimento.ATIVO;
        this.codigoOperacao = codigo;
    }

    public boolean isAtivo() {
        return status == StatusInvestimento.ATIVO;
    }

    /** Dias corridos aplicados: até hoje ou, se já resgatado, até o resgate. */
    public long diasAplicados(LocalDate hoje) {
        LocalDate fim = isAtivo() ? hoje : dataResgate;
        return Math.max(ChronoUnit.DAYS.between(dataAplicacao, fim), 0);
    }

    public LocalDate dataLiberacao() {
        return dataAplicacao.plusDays(produto.getCarenciaDias());
    }

    public boolean isLiberado(LocalDate hoje) {
        return !hoje.isBefore(dataLiberacao());
    }

    public BigDecimal rendimentoBruto(LocalDate hoje) {
        return isAtivo() ? produto.rendimentoBruto(valorAplicado, diasAplicados(hoje)) : rendimentoResgate;
    }

    public BigDecimal aliquotaIr(LocalDate hoje) {
        return produto.getRegime().aliquota(diasAplicados(hoje));
    }

    /** IR que seria cobrado se o resgate fosse hoje (ou o que foi cobrado, se já resgatado). */
    public BigDecimal imposto(LocalDate hoje) {
        return isAtivo() ? produto.imposto(rendimentoBruto(hoje), diasAplicados(hoje)) : impostoResgate;
    }

    /** Quanto volta para a conta: aplicado + rendimento - IR. */
    public BigDecimal valorLiquido(LocalDate hoje) {
        return isAtivo() ? valorAplicado.add(rendimentoBruto(hoje)).subtract(imposto(hoje)) : valorResgatado;
    }

    /** Resgate total: devolve o valor líquido para a mesma conta de onde o dinheiro saiu. */
    public Lancamento resgatar(LocalDateTime agora) {
        LocalDate hoje = agora.toLocalDate();
        if (!isAtivo()) {
            throw new RegraNegocioException("Este investimento já foi resgatado");
        }
        if (!isLiberado(hoje)) {
            throw new RegraNegocioException(produto.getNome() + " tem carência de " + produto.getCarenciaDias()
                    + " dias. O resgate fica liberado em " + dataLiberacao().format(DATA));
        }

        BigDecimal rendimento = rendimentoBruto(hoje);
        BigDecimal imposto = imposto(hoje);
        BigDecimal liquido = valorLiquido(hoje);

        Lancamento credito = conta.creditar(TipoLancamento.RESGATE, liquido, "Resgate de " + produto.getNome(),
                Categoria.INVESTIMENTO, null, codigoOperacao, agora);

        this.rendimentoResgate = rendimento;
        this.impostoResgate = imposto;
        this.valorResgatado = liquido;
        this.dataResgate = hoje;
        this.status = StatusInvestimento.RESGATADO;
        return credito;
    }
}
