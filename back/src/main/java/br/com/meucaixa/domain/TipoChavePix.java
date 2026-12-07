package br.com.meucaixa.domain;

import br.com.meucaixa.exception.RegraNegocioException;

import java.util.UUID;

/**
 * Cada tipo de chave sabe se normalizar e se validar (polimorfismo com enum:
 * cada constante implementa os métodos abstratos do seu jeito).
 */
public enum TipoChavePix {

    CPF {
        @Override
        public String normalizar(String valor) {
            return Cpf.normalizar(valor);
        }

        @Override
        public void validar(String chave, Cliente titular) {
            if (!Cpf.isValido(chave)) {
                throw new RegraNegocioException("CPF inválido");
            }
            if (!chave.equals(titular.getCpf())) {
                throw new RegraNegocioException("A chave CPF precisa ser o CPF do titular da conta");
            }
        }
    },

    EMAIL {
        @Override
        public String normalizar(String valor) {
            return valor == null ? "" : valor.trim().toLowerCase();
        }

        @Override
        public void validar(String chave, Cliente titular) {
            if (chave.length() > 77 || !chave.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
                throw new RegraNegocioException("E-mail inválido para chave Pix");
            }
        }
    },

    /** Gravado no formato internacional: "(51) 99999-8888" -> "+5551999998888". */
    TELEFONE {
        @Override
        public String normalizar(String valor) {
            String digitos = valor == null ? "" : valor.replaceAll("\\D", "");
            if (digitos.length() == 10 || digitos.length() == 11) {
                digitos = "55" + digitos;
            }
            return "+" + digitos;
        }

        @Override
        public void validar(String chave, Cliente titular) {
            if (!chave.matches("^\\+55\\d{10,11}$")) {
                throw new RegraNegocioException("Telefone inválido. Informe DDD + número, ex.: (51) 99999-8888");
            }
        }
    },

    /** Gerada pelo banco: o valor enviado é ignorado. */
    ALEATORIA {
        @Override
        public String normalizar(String valor) {
            return UUID.randomUUID().toString();
        }

        @Override
        public void validar(String chave, Cliente titular) {
            // A chave aleatória é criada pelo próprio banco, então é sempre válida.
        }
    };

    public abstract String normalizar(String valor);

    public abstract void validar(String chave, Cliente titular);
}
