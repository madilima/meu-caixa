import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { ApiService } from '../../api.service';
import { CATEGORIAS_DESPESA, Categoria, Conta, Extrato, TipoConta } from '../../models';
import { Avisos, PainelAvisos } from '../../shared/avisos';
import { ClienteAtual } from '../../shared/cliente-atual';
import { dataIso, emReais } from '../../shared/formatos';
import { Icone } from '../../shared/icone';
import { RotuloPipe } from '../../shared/rotulo.pipe';

type Operacao = 'depositar' | 'sacar' | 'pagar' | 'limite';

/** Página /contas: contas do cliente, depósito, saque, pagamento, limite, encerramento e extrato. */
@Component({
  imports: [CurrencyPipe, DatePipe, FormsModule, Icone, PainelAvisos, RotuloPipe],
  selector: 'app-contas',
  templateUrl: './contas.html',
})
export class Contas {
  private readonly api = inject(ApiService);
  protected readonly clienteAtual = inject(ClienteAtual);

  protected readonly avisos = new Avisos();
  protected readonly categorias = CATEGORIAS_DESPESA;

  protected readonly contas = signal<Conta[]>([]);
  protected readonly selecionadaId = signal<number | null>(null);
  protected readonly selecionada = computed(
    () => this.contas().find((conta) => conta.id === this.selecionadaId()) ?? null,
  );
  protected readonly extrato = signal<Extrato | null>(null);

  protected readonly operacoes: { valor: Operacao; rotulo: string }[] = [
    { valor: 'depositar', rotulo: 'Depositar' },
    { valor: 'sacar', rotulo: 'Sacar' },
    { valor: 'pagar', rotulo: 'Pagar conta' },
    { valor: 'limite', rotulo: 'Limite' },
  ];
  protected operacao: Operacao = 'depositar';
  protected form = { valor: null as number | null, descricao: '', categoria: 'CONTAS' as Categoria };

  protected readonly periodos = [7, 30, 90];
  protected periodo = 30;

  protected readonly abrindo = signal(false);
  protected nova = { tipo: 'CORRENTE' as TipoConta, limite: 500 as number | null };

  constructor() {
    effect(() => {
      const cliente = this.clienteAtual.atual();
      if (cliente) {
        untracked(() => {
          this.selecionadaId.set(null);
          this.carregarContas(cliente.id);
        });
      }
    });
  }

  protected selecionar(conta: Conta): void {
    this.selecionadaId.set(conta.id);
    if (conta.tipo === 'POUPANCA' && (this.operacao === 'pagar' || this.operacao === 'limite')) {
      this.operacao = 'depositar';
    }
    this.form.valor = this.operacao === 'limite' ? conta.limite : null;
    this.carregarExtrato();
  }

  protected escolherOperacao(operacao: Operacao): void {
    this.operacao = operacao;
    this.form.valor = operacao === 'limite' ? (this.selecionada()?.limite ?? null) : null;
  }

  protected escolherPeriodo(dias: number): void {
    this.periodo = dias;
    this.carregarExtrato();
  }

  protected executar(): void {
    const conta = this.selecionada();
    const valor = Number(this.form.valor);
    if (!conta || !(valor >= 0)) {
      this.avisos.alerta('Informe um valor válido');
      return;
    }

    const acoes: Record<Operacao, () => Observable<unknown>> = {
      depositar: () => this.api.depositar(conta.id, valor, this.form.descricao),
      sacar: () => this.api.sacar(conta.id, valor),
      pagar: () => this.api.pagar(conta.id, this.form.descricao, valor, this.form.categoria),
      limite: () => this.api.alterarLimite(conta.id, valor),
    };
    const mensagens: Record<Operacao, string> = {
      depositar: `Depósito de ${emReais(valor)} feito`,
      sacar: `Saque de ${emReais(valor)} feito`,
      pagar: `Pagamento de ${emReais(valor)} feito`,
      limite: `Limite alterado para ${emReais(valor)}`,
    };

    acoes[this.operacao]().subscribe({
      next: () => {
        this.avisos.ok(mensagens[this.operacao]);
        this.form = { valor: this.operacao === 'limite' ? valor : null, descricao: '', categoria: this.form.categoria };
        this.atualizarTudo();
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  protected abrirConta(): void {
    const cliente = this.clienteAtual.atual();
    if (!cliente) {
      return;
    }
    const limite = this.nova.tipo === 'CORRENTE' ? this.nova.limite : null;
    this.api.abrirConta(cliente.id, this.nova.tipo, limite).subscribe({
      next: (conta) => {
        this.avisos.ok(`Conta ${conta.numero} aberta`);
        this.abrindo.set(false);
        this.selecionadaId.set(conta.id);
        this.atualizarTudo();
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  protected encerrar(conta: Conta): void {
    if (!confirm(`Encerrar a conta ${conta.numero}? As chaves Pix dela serão excluídas.`)) {
      return;
    }
    this.api.encerrarConta(conta.id).subscribe({
      next: () => {
        this.avisos.ok(`Conta ${conta.numero} encerrada`);
        this.atualizarTudo();
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  private atualizarTudo(): void {
    const cliente = this.clienteAtual.atual();
    if (cliente) {
      this.carregarContas(cliente.id);
    }
  }

  private carregarContas(clienteId: number): void {
    this.api.listarContas(clienteId).subscribe({
      next: (contas) => {
        this.contas.set(contas);
        const atual = contas.find((conta) => conta.id === this.selecionadaId());
        const escolhida = atual ?? contas.find((conta) => conta.status === 'ATIVA') ?? contas[0];
        if (escolhida) {
          this.selecionadaId.set(escolhida.id);
          this.carregarExtrato();
        } else {
          this.selecionadaId.set(null);
          this.extrato.set(null);
        }
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  private carregarExtrato(): void {
    const id = this.selecionadaId();
    if (id === null) {
      return;
    }
    const fim = new Date();
    const inicio = new Date();
    inicio.setDate(fim.getDate() - (this.periodo - 1));
    this.api.extrato(id, dataIso(inicio), dataIso(fim)).subscribe({
      next: (extrato) => this.extrato.set(extrato),
      error: (erro) => this.avisos.falha(erro),
    });
  }
}
