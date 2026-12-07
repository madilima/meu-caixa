import { Component, input } from '@angular/core';

/**
 * Símbolo do Meu Caixa: uma caixa (quadrado arredondado) com uma fenda no
 * topo e uma moeda entrando. Monocromático: desenha com a cor do texto
 * (currentColor), então acompanha o tema de onde for colocado.
 * O mesmo desenho está em public/favicon.svg.
 */
@Component({
  selector: 'app-logo',
  host: { style: 'display: inline-flex' },
  template: `
    <svg viewBox="0 0 64 64" [attr.width]="tamanho()" [attr.height]="tamanho()" aria-hidden="true">
      <circle cx="32" cy="13" r="8" fill="currentColor" />
      <rect x="7" y="25" width="50" height="32" rx="10" fill="none" stroke="currentColor" stroke-width="5" />
      <path d="M22 34h20M18 46h8" fill="none" stroke="currentColor" stroke-width="5" stroke-linecap="round" />
    </svg>
  `,
})
export class Logo {
  readonly tamanho = input(40);
}
