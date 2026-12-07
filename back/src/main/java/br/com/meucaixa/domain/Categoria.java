package br.com.meucaixa.domain;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/** Classificação dos lançamentos, usada no controle de gastos. */
@Getter
public enum Categoria {

    ALIMENTACAO("Alimentação", GrupoCategoria.DESPESA),
    MORADIA("Moradia", GrupoCategoria.DESPESA),
    TRANSPORTE("Transporte", GrupoCategoria.DESPESA),
    SAUDE("Saúde", GrupoCategoria.DESPESA),
    EDUCACAO("Educação", GrupoCategoria.DESPESA),
    LAZER("Lazer", GrupoCategoria.DESPESA),
    COMPRAS("Compras", GrupoCategoria.DESPESA),
    CONTAS("Contas e serviços", GrupoCategoria.DESPESA),
    OUTROS("Outros", GrupoCategoria.DESPESA),
    RECEITA("Receitas", GrupoCategoria.RECEITA),
    TRANSFERENCIA("Entre minhas contas", GrupoCategoria.INTERNA),
    INVESTIMENTO("Investimentos", GrupoCategoria.INTERNA);

    private final String nome;
    private final GrupoCategoria grupo;

    Categoria(String nome, GrupoCategoria grupo) {
        this.nome = nome;
        this.grupo = grupo;
    }

    public boolean isDespesa() {
        return grupo == GrupoCategoria.DESPESA;
    }

    public static List<Categoria> despesas() {
        return Arrays.stream(values()).filter(Categoria::isDespesa).toList();
    }

    /** Débito nunca é receita e crédito nunca é despesa. */
    public boolean aceita(Natureza natureza) {
        return natureza == Natureza.DEBITO ? grupo != GrupoCategoria.RECEITA : grupo != GrupoCategoria.DESPESA;
    }
}
