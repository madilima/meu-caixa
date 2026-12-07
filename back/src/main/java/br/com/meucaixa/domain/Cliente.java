package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Objects;

/** Pessoa física titular de contas no banco. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // exigido pelo JPA
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    // Só os 11 dígitos.
    private String cpf;

    // Sempre em minúsculas, para que "Ana@Email.com" e "ana@email.com" sejam o mesmo e-mail.
    private String email;

    private LocalDate dataCadastro;

    public Cliente(String nome, String cpf, String email, LocalDate hoje) {
        String cpfNormalizado = Cpf.normalizar(cpf);
        if (!Cpf.isValido(cpfNormalizado)) {
            throw new RegraNegocioException("CPF inválido");
        }
        this.nome = nome.trim().replaceAll("\\s+", " ");
        this.cpf = cpfNormalizado;
        this.email = normalizarEmail(email);
        this.dataCadastro = hoje;
    }

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase();
    }

    /**
     * Compara pelo id quando os dois já foram salvos. Funciona também com o proxy
     * do Hibernate (relacionamento LAZY), que devolve o id sem ir ao banco.
     */
    public boolean mesmoQue(Cliente outro) {
        return this == outro || (outro != null && id != null && Objects.equals(id, outro.getId()));
    }
}
