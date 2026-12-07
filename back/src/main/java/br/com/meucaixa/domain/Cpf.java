package br.com.meucaixa.domain;

/**
 * Regras do CPF: normalização (só dígitos), validação dos dígitos verificadores
 * e máscara para exibir o CPF de outra pessoa (ex.: na confirmação do Pix).
 */
public final class Cpf {

    private Cpf() {
    }

    /** "123.456.789-09" -> "12345678909". */
    public static String normalizar(String cpf) {
        return cpf == null ? "" : cpf.replaceAll("\\D", "");
    }

    /** Confere os dois dígitos verificadores. Sequências repetidas (111.111.111-11) são inválidas. */
    public static boolean isValido(String cpf) {
        String digitos = normalizar(cpf);
        if (digitos.length() != 11 || digitos.chars().distinct().count() == 1) {
            return false;
        }
        return digitoVerificador(digitos, 9) == digitos.charAt(9) - '0'
                && digitoVerificador(digitos, 10) == digitos.charAt(10) - '0';
    }

    /** "12345678909" -> "***.456.789-**", como os bancos mostram na confirmação do Pix. */
    public static String mascarar(String cpf) {
        String digitos = normalizar(cpf);
        return "***." + digitos.substring(3, 6) + "." + digitos.substring(6, 9) + "-**";
    }

    private static int digitoVerificador(String digitos, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (digitos.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
