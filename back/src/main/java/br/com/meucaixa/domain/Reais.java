package br.com.meucaixa.domain;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Formata valores para as mensagens de erro: 4954.1 -> "R$ 4.954,10". */
public final class Reais {

    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");

    private Reais() {
    }

    public static String formatar(BigDecimal valor) {
        // NumberFormat não é thread-safe, então cada chamada cria o seu.
        // O espaço depois do "R$" vem como não separável ( ); trocamos pelo comum.
        return NumberFormat.getCurrencyInstance(BRASIL).format(valor).replace(' ', ' ');
    }
}
