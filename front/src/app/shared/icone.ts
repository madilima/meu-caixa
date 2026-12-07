import { Component, computed, input } from '@angular/core';

// Ícones de traço simples (24x24), desenhados como caminhos SVG.
const ICONES = {
  painel: ['M3 3h7v9H3z', 'M14 3h7v5h-7z', 'M14 12h7v9h-7z', 'M3 16h7v5H3z'],
  contas: [
    'M19 7V5a2 2 0 0 0-2-2H5a2 2 0 0 0 0 4h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5',
    'M17 14h.01',
  ],
  transferir: ['M7 4 3 8l4 4', 'M3 8h14', 'm17 20 4-4-4-4', 'M21 16H7'],
  pix: ['m12 2 10 10-10 10L2 12z', 'm12 8 4 4-4 4-4-4z'],
  investimentos: ['m22 7-8.5 8.5-5-5L2 17', 'M16 7h6v6'],
  gastos: ['M21.2 15.9A10 10 0 1 1 8 2.8', 'M22 12A10 10 0 0 0 12 2v10z'],
  clientes: [
    'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2',
    'M13 7a4 4 0 1 1-8 0a4 4 0 0 1 8 0z',
    'M22 21v-2a4 4 0 0 0-3-3.87',
    'M16 3.13a4 4 0 0 1 0 7.75',
  ],
  cofre: ['M3 4h18v15H3z', 'M6 19v2', 'M18 19v2', 'M15 11.5a3 3 0 1 1-6 0a3 3 0 0 1 6 0z', 'M12 8.5V7'],
  desce: ['M12 5v14', 'm19 12-7 7-7-7'],
  sobe: ['M12 19V5', 'm5 12 7-7 7 7'],
  alerta: [
    'M12 9v4',
    'M12 17h.01',
    'M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z',
  ],
  check: ['M20 6 9 17l-5-5'],
  mais: ['M12 5v14', 'M5 12h14'],
  lixeira: ['M3 6h18', 'M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6', 'M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2'],
  esquerda: ['m15 18-6-6 6-6'],
  direita: ['m9 18 6-6-6-6'],
  relogio: ['M22 12a10 10 0 1 1-20 0a10 10 0 0 1 20 0z', 'M12 6v6l4 2'],
  escudo: ['M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z'],
  sol: [
    'M16 12a4 4 0 1 1-8 0a4 4 0 0 1 8 0z',
    'M12 2v2',
    'M12 20v2',
    'm4.93 4.93 1.41 1.41',
    'm17.66 17.66 1.41 1.41',
    'M2 12h2',
    'M20 12h2',
    'm6.34 17.66-1.41 1.41',
    'm19.07 4.93-1.41 1.41',
  ],
  lua: ['M12 3a6 6 0 0 0 9 9a9 9 0 1 1-9-9z'],
} as const;

export type NomeIcone = keyof typeof ICONES;

/** <app-icone nome="pix" /> — herda a cor do texto (currentColor). */
@Component({
  selector: 'app-icone',
  host: { style: 'display: inline-flex' },
  template: `
    <svg
      viewBox="0 0 24 24"
      [attr.width]="tamanho()"
      [attr.height]="tamanho()"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
    >
      @for (caminho of caminhos(); track caminho) {
        <path [attr.d]="caminho" />
      }
    </svg>
  `,
})
export class Icone {
  readonly nome = input.required<NomeIcone>();
  readonly tamanho = input(18);
  protected readonly caminhos = computed(() => ICONES[this.nome()]);
}
