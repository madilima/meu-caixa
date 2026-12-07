import { DOCUMENT, Injectable, effect, inject, signal } from '@angular/core';

export type Tema = 'claro' | 'escuro';

/** Mesma chave lida pelo script em index.html, que aplica o tema antes da primeira pintura. */
const CHAVE = 'meu-caixa-tema';

/**
 * Tema da interface. Sem escolha salva, segue o sistema operacional (e muda junto
 * com ele); depois que a pessoa escolhe, a escolha fica no localStorage.
 * O tema vai para o atributo data-tema do <html>, que troca os tokens de styles.css.
 */
@Injectable({ providedIn: 'root' })
export class TemaService {
  private readonly documento = inject(DOCUMENT);
  private readonly sistemaEscuro = this.documento.defaultView?.matchMedia('(prefers-color-scheme: dark)');

  readonly atual = signal<Tema>(this.salvo() ?? this.doSistema());

  constructor() {
    effect(() => {
      this.documento.documentElement.dataset['tema'] = this.atual();
    });

    this.sistemaEscuro?.addEventListener('change', () => {
      if (!this.salvo()) {
        this.atual.set(this.doSistema());
      }
    });
  }

  escolher(tema: Tema): void {
    this.atual.set(tema);
    try {
      localStorage.setItem(CHAVE, tema);
    } catch {
      // Navegação privada ou armazenamento bloqueado: o tema vale só para esta visita.
    }
  }

  private salvo(): Tema | null {
    try {
      const valor = localStorage.getItem(CHAVE);
      return valor === 'claro' || valor === 'escuro' ? valor : null;
    } catch {
      return null;
    }
  }

  private doSistema(): Tema {
    return this.sistemaEscuro?.matches ? 'escuro' : 'claro';
  }
}
