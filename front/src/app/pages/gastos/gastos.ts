import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { ApiService } from '../../api.service';
import { Gastos as RelatorioGastos } from '../../models';
import { Avisos, PainelAvisos } from '../../shared/avisos';
import { ClienteAtual } from '../../shared/cliente-atual';
import { nomeDoMes } from '../../shared/formatos';
import { GastosBarras } from '../../shared/gastos-barras';
import { Icone } from '../../shared/icone';
import { RotuloPipe } from '../../shared/rotulo.pipe';

/** "2026-11" a partir de uma data local. */
function mesIso(data: Date): string {
  return `${data.getFullYear()}-${String(data.getMonth() + 1).padStart(2, '0')}`;
}

/** Soma (ou subtrai) meses de um "2026-11". */
function somarMeses(mes: string, quantidade: number): string {
  const [ano, numero] = mes.split('-').map(Number);
  return mesIso(new Date(ano, numero - 1 + quantidade, 1));
}

/** Página /gastos: relatório mensal por categoria, comparação com o mês anterior e maiores gastos. */
@Component({
  imports: [CurrencyPipe, DatePipe, DecimalPipe, GastosBarras, Icone, PainelAvisos, RotuloPipe],
  selector: 'app-gastos',
  templateUrl: './gastos.html',
})
export class Gastos {
  private readonly api = inject(ApiService);
  protected readonly clienteAtual = inject(ClienteAtual);

  protected readonly avisos = new Avisos();
  protected readonly mesAtual = mesIso(new Date());
  protected readonly mes = signal(this.mesAtual);
  protected readonly relatorio = signal<RelatorioGastos | null>(null);
  protected readonly nomeDoMes = nomeDoMes;

  protected readonly mesAnterior = computed(() => somarMeses(this.mes(), -1));
  protected readonly maiorCategoria = computed(() => this.relatorio()?.categorias[0] ?? null);

  constructor() {
    effect(() => {
      const cliente = this.clienteAtual.atual();
      const mes = this.mes();
      if (cliente) {
        untracked(() => this.carregar(cliente.id, mes));
      }
    });
  }

  protected navegar(quantidade: number): void {
    this.mes.set(somarMeses(this.mes(), quantidade));
  }

  private carregar(clienteId: number, mes: string): void {
    this.api.gastos(clienteId, mes).subscribe({
      next: (relatorio) => this.relatorio.set(relatorio),
      error: (erro) => this.avisos.falha(erro),
    });
  }
}
