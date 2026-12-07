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
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Apelido de uma conta para receber Pix (CPF, e-mail, telefone ou aleatória). */
@Entity
@Table(name = "chave_pix")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChavePix {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private TipoChavePix tipo;

    private String valor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_id")
    private Conta conta;

    private LocalDateTime dataCriacao;

    public ChavePix(Conta conta, TipoChavePix tipo, String valorInformado, LocalDateTime agora) {
        conta.exigirAtiva();
        String chave = tipo.normalizar(valorInformado);
        tipo.validar(chave, conta.getTitular());

        this.conta = conta;
        this.tipo = tipo;
        this.valor = chave;
        this.dataCriacao = agora;
    }
}
