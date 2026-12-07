import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { GastoCategoria } from '../models';

/**
 * Gastos por categoria em barras horizontais, do maior para o menor. Uma série
 * só (a cor é a mesma das "Saídas" no gráfico de fluxo): quem identifica cada
 * barra é o nome ao lado, não a cor. Valor e percentual ficam sempre visíveis.
 *
 * Com [limite], mostra as maiores categorias e junta o resto em "Outras".
 */
@Component({
  selector: 'app-gastos-barras',
  imports: [CurrencyPipe, DecimalPipe],
  template: `
    @if (linhas().length) {
      <ul class="barras">
        @for (linha of linhas(); track linha.nome) {
          <li [attr.title]="linha.nome + ': ' + (linha.valor | currency) + ' (' + (linha.percentual | number: '1.1-1') + '%)'">
            <span class="barras-nome">{{ linha.nome }}</span>
            <span class="barras-trilho"><span [style.width.%]="linha.largura"></span></span>
            <span class="barras-valor">
              <span class="valor">{{ linha.valor | currency }}</span>
              <small>{{ linha.percentual | number: '1.1-1' }}%</small>
            </span>
          </li>
        }
      </ul>
    } @else {
      <p class="vazio-bloco">Nenhum gasto neste mês</p>
    }
  `,
})
export class GastosBarras {
  readonly categorias = input.required<GastoCategoria[]>();
  readonly limite = input(0);

  protected readonly linhas = computed(() => {
    const todas = this.categorias();
    const limite = this.limite();
    let visiveis: { nome: string; valor: number; percentual: number }[] = todas;

    if (limite > 0 && todas.length > limite) {
      const resto = todas.slice(limite - 1);
      visiveis = [
        ...todas.slice(0, limite - 1),
        {
          nome: `Outras (${resto.length})`,
          valor: resto.reduce((total, item) => total + item.valor, 0),
          percentual: resto.reduce((total, item) => total + item.percentual, 0),
        },
      ];
    }

    const maior = Math.max(...visiveis.map((item) => item.valor), 1);
    return visiveis.map((item) => ({ ...item, largura: (item.valor / maior) * 100 }));
  });
}
