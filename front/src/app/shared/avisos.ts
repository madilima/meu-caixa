import { HttpErrorResponse } from '@angular/common/http';
import { Component, input, signal } from '@angular/core';

/**
 * Estado das mensagens de retorno de uma página. Só uma aparece por vez:
 * mostrar um sucesso apaga o erro anterior e vice-versa.
 */
export class Avisos {
  readonly sucesso = signal('');
  readonly erro = signal('');

  ok(texto: string): void {
    this.erro.set('');
    this.sucesso.set(texto);
  }

  /** Erro detectado no próprio front (ex.: campo não preenchido). */
  alerta(texto: string): void {
    this.sucesso.set('');
    this.erro.set(texto);
  }

  /** Erro vindo da API, que responde no formato { "mensagem": "..." }. */
  falha(erro: HttpErrorResponse): void {
    this.alerta(erro.error?.mensagem ?? 'Não foi possível conectar com a API. Ela está rodando?');
  }
}

/** Exibe as mensagens de um objeto Avisos: <app-avisos [avisos]="avisos" /> */
@Component({
  selector: 'app-avisos',
  template: `
    @if (avisos().erro()) {
      <p class="mensagem erro" role="alert">{{ avisos().erro() }}</p>
    }
    @if (avisos().sucesso()) {
      <p class="mensagem" role="status">{{ avisos().sucesso() }}</p>
    }
  `,
})
export class PainelAvisos {
  readonly avisos = input.required<Avisos>();
}
