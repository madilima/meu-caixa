import { CurrencyPipe, DatePipe, PercentPipe } from '@angular/common';
import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../api.service';
import { Conta, Investimento, Produto, Simulacao, StatusInvestimento } from '../../models';
import { Avisos, PainelAvisos } from '../../shared/avisos';
import { ClienteAtual } from '../../shared/cliente-atual';
import { emReais } from '../../shared/formatos';
import { Icone } from '../../shared/icone';
import { RotuloPipe } from '../../shared/rotulo.pipe';

/** Página /investimentos: produtos, simulador com IR, aplicação e carteira com resgate. */
@Component({
  imports: [CurrencyPipe, DatePipe, FormsModule, Icone, PainelAvisos, PercentPipe, RotuloPipe],
  selector: 'app-investimentos',
  templateUrl: './investimentos.html',
})
export class Investimentos {
  private readonly api = inject(ApiService);
  protected readonly clienteAtual = inject(ClienteAtual);

  protected readonly avisos = new Avisos();
  protected readonly produtos = signal<Produto[]>([]);
  protected readonly contas = signal<Conta[]>([]);
  protected readonly contasAtivas = computed(() => this.contas().filter((conta) => conta.status === 'ATIVA'));
  protected readonly carteira = signal<Investimento[]>([]);

  protected readonly produtoEscolhido = signal<Produto | null>(null);
  protected readonly simulacao = signal<Simulacao | null>(null);
  protected aplicacao = { contaId: 0, valor: 1000 as number | null, dias: 365 };
  protected readonly prazos = [
    { dias: 30, rotulo: '1 mês' },
    { dias: 180, rotulo: '6 meses' },
    { dias: 365, rotulo: '1 ano' },
    { dias: 730, rotulo: '2 anos' },
    { dias: 1095, rotulo: '3 anos' },
  ];

  protected filtro: '' | StatusInvestimento = 'ATIVO';
  protected readonly filtros: { valor: '' | StatusInvestimento; rotulo: string }[] = [
    { valor: 'ATIVO', rotulo: 'Ativos' },
    { valor: 'RESGATADO', rotulo: 'Resgatados' },
    { valor: '', rotulo: 'Todos' },
  ];

  // Os indicadores usam sempre os ativos, qualquer que seja o filtro da tabela.
  protected readonly ativos = signal<Investimento[]>([]);
  protected readonly totalAplicado = computed(() => this.somar(this.ativos(), 'valorAplicado'));
  protected readonly totalRendimento = computed(() => this.somar(this.ativos(), 'rendimentoBruto'));
  protected readonly totalImposto = computed(() => this.somar(this.ativos(), 'imposto'));
  protected readonly totalLiquido = computed(() => this.somar(this.ativos(), 'valorLiquido'));

  constructor() {
    this.api.produtos().subscribe({
      next: (produtos) => this.produtos.set(produtos),
      error: (erro) => this.avisos.falha(erro),
    });

    effect(() => {
      const cliente = this.clienteAtual.atual();
      if (cliente) {
        untracked(() => this.carregar(cliente.id));
      }
    });
  }

  protected escolher(produto: Produto): void {
    this.produtoEscolhido.set(produto);
    if ((this.aplicacao.valor ?? 0) < produto.valorMinimo) {
      this.aplicacao.valor = produto.valorMinimo;
    }
    this.aplicacao.dias = Math.max(this.aplicacao.dias, produto.carenciaDias || 30);
    this.simular();
  }

  protected simular(): void {
    const produto = this.produtoEscolhido();
    const valor = Number(this.aplicacao.valor);
    if (!produto || !(valor > 0)) {
      this.simulacao.set(null);
      return;
    }
    this.api.simular(produto.codigo, valor, this.aplicacao.dias).subscribe({
      next: (simulacao) => this.simulacao.set(simulacao),
      error: () => this.simulacao.set(null),
    });
  }

  protected aplicar(): void {
    const produto = this.produtoEscolhido();
    if (!produto || !this.aplicacao.valor) {
      return;
    }
    this.api.aplicar(this.aplicacao.contaId, produto.codigo, this.aplicacao.valor).subscribe({
      next: (investimento) => {
        this.avisos.ok(`${emReais(investimento.valorAplicado)} aplicados em ${investimento.produtoNome}`);
        this.produtoEscolhido.set(null);
        this.filtro = 'ATIVO';
        this.recarregar();
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  protected resgatar(investimento: Investimento): void {
    const texto =
      `Resgatar ${investimento.produtoNome}? Voltam ${emReais(investimento.valorLiquido)} ` +
      `para a conta ${investimento.contaNumero} (IR de ${emReais(investimento.imposto)}).`;
    if (!confirm(texto)) {
      return;
    }
    this.api.resgatar(investimento.id).subscribe({
      next: (resgatado) => {
        this.avisos.ok(`Resgate de ${emReais(resgatado.valorLiquido)} creditado na conta ${resgatado.contaNumero}`);
        this.recarregar();
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  protected filtrar(status: '' | StatusInvestimento): void {
    this.filtro = status;
    this.recarregar();
  }

  private recarregar(): void {
    const cliente = this.clienteAtual.atual();
    if (cliente) {
      this.carregar(cliente.id);
    }
  }

  private carregar(clienteId: number): void {
    this.api.listarContas(clienteId).subscribe({
      next: (contas) => {
        this.contas.set(contas);
        if (!contas.some((conta) => conta.id === this.aplicacao.contaId && conta.status === 'ATIVA')) {
          this.aplicacao.contaId = contas.find((conta) => conta.status === 'ATIVA')?.id ?? 0;
        }
      },
      error: (erro) => this.avisos.falha(erro),
    });
    this.api.listarInvestimentos(clienteId, 'ATIVO').subscribe({
      next: (ativos) => this.ativos.set(ativos),
      error: (erro) => this.avisos.falha(erro),
    });
    this.api.listarInvestimentos(clienteId, this.filtro).subscribe({
      next: (carteira) => this.carteira.set(carteira),
      error: (erro) => this.avisos.falha(erro),
    });
  }

  private somar(itens: Investimento[], campo: 'valorAplicado' | 'rendimentoBruto' | 'imposto' | 'valorLiquido') {
    return itens.reduce((total, item) => total + item[campo], 0);
  }
}
