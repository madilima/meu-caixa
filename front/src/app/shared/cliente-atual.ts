import { Injectable, inject, signal } from '@angular/core';
import { ApiService } from '../api.service';
import { Cliente } from '../models';

/** Chave do localStorage com o id do cliente escolhido no menu. */
const CHAVE = 'meu-caixa-cliente';

/**
 * Cliente "logado": o projeto não tem autenticação, então o menu lateral
 * permite escolher de qual cliente são as contas, os gastos e os investimentos
 * mostrados. A escolha fica salva para a próxima visita.
 */
@Injectable({ providedIn: 'root' })
export class ClienteAtual {
  private readonly api = inject(ApiService);

  readonly clientes = signal<Cliente[]>([]);
  readonly atual = signal<Cliente | null>(null);
  readonly erro = signal('');

  constructor() {
    this.recarregar();
  }

  /** Busca a lista e mantém o cliente salvo (ou o primeiro, se o salvo não existir mais). */
  recarregar(selecionar?: number): void {
    this.api.listarClientes().subscribe({
      next: (clientes) => {
        this.clientes.set(clientes);
        this.erro.set('');
        const desejado = selecionar ?? this.salvo();
        this.atual.set(clientes.find((cliente) => cliente.id === desejado) ?? clientes[0] ?? null);
      },
      error: () => this.erro.set('Não foi possível conectar com a API. Ela está rodando?'),
    });
  }

  escolher(id: number): void {
    const cliente = this.clientes().find((item) => item.id === id) ?? null;
    this.atual.set(cliente);
    try {
      localStorage.setItem(CHAVE, String(id));
    } catch {
      // Armazenamento bloqueado: a escolha vale só para esta visita.
    }
  }

  private salvo(): number | null {
    try {
      const valor = Number(localStorage.getItem(CHAVE));
      return Number.isInteger(valor) && valor > 0 ? valor : null;
    } catch {
      return null;
    }
  }
}
