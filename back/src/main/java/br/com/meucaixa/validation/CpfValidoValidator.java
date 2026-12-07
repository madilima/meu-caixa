package br.com.meucaixa.validation;

import br.com.meucaixa.domain.Cpf;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfValidoValidator implements ConstraintValidator<CpfValido, String> {

    /** Campo vazio passa: quem cobra o preenchimento é o @NotBlank. */
    @Override
    public boolean isValid(String cpf, ConstraintValidatorContext context) {
        return cpf == null || cpf.isBlank() || Cpf.isValido(cpf);
    }
}
