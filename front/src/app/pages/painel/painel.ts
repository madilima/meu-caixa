import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../api.service';
import { ResumoCliente } from '../../models';
import { Avisos, PainelAvisos } from '../../shared/avisos';
import { ClienteAtual } from '../../shared/cliente-atual';
import { GastosBarras } from '../../shared/gastos-barras';
import { GraficoFluxo } from '../../shared/grafico-fluxo';
import { Icone } from '../../shared/icone';
import { nomeDoMes } from '../../shared/formatos';
import { RotuloPipe } from '../../shared/rotulo.pipe';

/** Página inicial do cliente: patrimônio, fluxo dos últimos meses, gastos do mês e últimas movimentações. */
@Component({
  imports: [CurrencyPipe, DatePipe, GastosBarras, GraficoFluxo, Icone, PainelAvisos, RotuloPipe, RouterLink],
  selector: 'app-painel',
  templateUrl: './painel.html',
})
export class Painel {
  private readonly api = inject(ApiService);
  protected readonly clienteAtual = inject(ClienteAtual);

  protected readonly avisos = new Avisos();
  protected readonly hoje = new Date();
  protected readonly resumo = signal<ResumoCliente | null>(null);
  protected readonly nomeDoMes = nomeDoMes;

  protected readonly primeiroNome = computed(() => this.resumo()?.cliente.nome.split(' ')[0] ?? '');
  protected readonly contasAtivas = computed(
    () => this.resumo()?.contas.filter((conta) => conta.status === 'ATIVA') ?? [],
  );

  constructor() {
    // Recarrega sempre que outro cliente é escolhido no menu.
    effect(() => {
      const cliente = this.clienteAtual.atual();
      if (cliente) {
        untracked(() => this.carregar(cliente.id));
      }
    });
  }

  private carregar(clienteId: number): void {
    this.api.resumo(clienteId).subscribe({
      next: (resumo) => this.resumo.set(resumo),
      error: (erro) => this.avisos.falha(erro),
    });
  }
}
