package br.com.meucaixa.domain;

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
import java.time.LocalDateTime;

/**
 * Uma linha do extrato. É imutável: depois de criado, nenhum campo muda.
 * Um estorno, por exemplo, seria um novo lançamento, nunca a edição deste.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lancamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_id")
    private Conta conta;

    @Enumerated(EnumType.STRING)
    private TipoLancamento tipo;

    // Sempre positivo: o sentido vem da natureza do tipo.
    private BigDecimal valor;

    // Saldo da conta logo depois deste lançamento (como no extrato do banco).
    private BigDecimal saldoApos;

    private LocalDateTime dataHora;
    private String descricao;

    @Enumerated(EnumType.STRING)
    private Categoria categoria;

    // Nome de quem está do outro lado (Pix e transferências).
    private String contraparte;

    // Liga os lançamentos de uma mesma operação (ex.: os dois lados de um Pix).
    private String codigoOperacao;

    // Visibilidade de pacote: lançamentos só nascem pelas operações da Conta.
    Lancamento(Conta conta, TipoLancamento tipo, BigDecimal valor, BigDecimal saldoApos, String descricao,
               Categoria categoria, String contraparte, String codigoOperacao, LocalDateTime dataHora) {
        if (!categoria.aceita(tipo.getNatureza())) {
            throw new IllegalArgumentException(
                    "A categoria " + categoria + " não combina com um lançamento de " + tipo.getNatureza());
        }
        this.conta = conta;
        this.tipo = tipo;
        this.valor = valor;
        this.saldoApos = saldoApos;
        this.descricao = descricao;
        this.categoria = categoria;
        this.contraparte = contraparte;
        this.codigoOperacao = codigoOperacao;
        this.dataHora = dataHora;
    }

    public Natureza getNatureza() {
        return tipo.getNatureza();
    }

    public boolean isCredito() {
        return getNatureza() == Natureza.CREDITO;
    }
}
