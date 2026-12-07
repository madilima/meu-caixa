import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../api.service';
import {
  CATEGORIAS_DESPESA,
  Categoria,
  ChavePix,
  Comprovante,
  ConsultaChave,
  Conta,
  TipoChavePix,
} from '../../models';
import { Avisos, PainelAvisos } from '../../shared/avisos';
import { ClienteAtual } from '../../shared/cliente-atual';
import { emReais, iniciais } from '../../shared/formatos';
import { Icone } from '../../shared/icone';
import { RotuloPipe } from '../../shared/rotulo.pipe';

type Aba = 'pix' | 'transferencia' | 'chaves';

/**
 * Página /transferir. O Pix segue os passos de um app de banco: digitar a
 * chave, conferir para quem vai (nome e CPF mascarado), informar o valor e
 * receber o comprovante.
 */
@Component({
  imports: [CurrencyPipe, DatePipe, FormsModule, Icone, PainelAvisos, RotuloPipe],
  selector: 'app-transferir',
  templateUrl: './transferir.html',
})
export class Transferir {
  private readonly api = inject(ApiService);
  protected readonly clienteAtual = inject(ClienteAtual);

  protected readonly avisos = new Avisos();
  protected readonly categorias = CATEGORIAS_DESPESA;
  protected readonly iniciais = iniciais;
  protected readonly tiposChave: TipoChavePix[] = ['CPF', 'EMAIL', 'TELEFONE', 'ALEATORIA'];

  protected aba: Aba = 'pix';
  protected readonly contas = signal<Conta[]>([]);
  protected readonly contasAtivas = computed(() => this.contas().filter((conta) => conta.status === 'ATIVA'));
  protected readonly minhasChaves = signal<ChavePix[]>([]);
  // Chaves de outros clientes, oferecidas como atalho para testar o Pix.
  protected readonly sugestoes = signal<ChavePix[]>([]);

  // ---------- Pix ----------
  protected pix = { origemId: 0, chave: '', valor: null as number | null, descricao: '', categoria: 'OUTROS' as Categoria };
  protected readonly destinatario = signal<ConsultaChave | null>(null);
  protected readonly comprovante = signal<Comprovante | null>(null);
  protected readonly paraMinhaConta = computed(() =>
    this.contas().some((conta) => conta.id === this.destinatario()?.contaId),
  );

  // ---------- Transferência ----------
  protected transferencia = {
    origemId: 0,
    agencia: '0001',
    numero: '',
    valor: null as number | null,
    descricao: '',
    categoria: 'OUTROS' as Categoria,
  };

  // ---------- Chaves ----------
  protected novaChave = { contaId: 0, tipo: 'EMAIL' as TipoChavePix, valor: '' };

  constructor() {
    effect(() => {
      const cliente = this.clienteAtual.atual();
      if (cliente) {
        untracked(() => {
          this.recomecar();
          this.carregar(cliente.id);
        });
      }
    });
  }

  protected escolherAba(aba: Aba): void {
    this.aba = aba;
    this.comprovante.set(null);
  }

  protected consultarChave(): void {
    if (!this.pix.chave.trim()) {
      this.avisos.alerta('Digite a chave Pix de quem vai receber');
      return;
    }
    this.api.consultarChave(this.pix.chave).subscribe({
      next: (destinatario) => {
        this.avisos.erro.set('');
        this.destinatario.set(destinatario);
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  protected usarSugestao(chave: ChavePix): void {
    this.pix.chave = chave.valor;
    this.consultarChave();
  }

  protected enviarPix(): void {
    const destinatario = this.destinatario();
    if (!destinatario || !this.pix.valor) {
      this.avisos.alerta('Informe o valor do Pix');
      return;
    }
    this.api
      .enviarPix({
        contaOrigemId: this.pix.origemId,
        chave: destinatario.chave,
        valor: this.pix.valor,
        descricao: this.pix.descricao,
        categoria: this.paraMinhaConta() ? null : this.pix.categoria,
      })
      .subscribe({
        next: (comprovante) => this.concluir(comprovante),
        error: (erro) => this.avisos.falha(erro),
      });
  }

  protected transferir(): void {
    if (!this.transferencia.valor) {
      this.avisos.alerta('Informe o valor da transferência');
      return;
    }
    this.api
      .transferir({
        contaOrigemId: this.transferencia.origemId,
        agencia: this.transferencia.agencia,
        numero: this.transferencia.numero.trim(),
        valor: this.transferencia.valor,
        descricao: this.transferencia.descricao,
        categoria: this.transferencia.categoria,
      })
      .subscribe({
        next: (comprovante) => this.concluir(comprovante),
        error: (erro) => this.avisos.falha(erro),
      });
  }

  protected cadastrarChave(): void {
    this.api.cadastrarChave(this.novaChave.contaId, this.novaChave.tipo, this.novaChave.valor).subscribe({
      next: (chave) => {
        this.avisos.ok(`Chave ${chave.valor} cadastrada`);
        this.novaChave.valor = '';
        this.carregarChaves();
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  protected excluirChave(chave: ChavePix): void {
    if (!confirm(`Excluir a chave ${chave.valor}?`)) {
      return;
    }
    this.api.excluirChave(chave.id).subscribe({
      next: () => {
        this.avisos.ok(`Chave ${chave.valor} excluída`);
        this.carregarChaves();
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  protected recomecar(): void {
    this.destinatario.set(null);
    this.comprovante.set(null);
    this.pix = { ...this.pix, chave: '', valor: null, descricao: '' };
    this.transferencia = { ...this.transferencia, numero: '', valor: null, descricao: '' };
  }

  private concluir(comprovante: Comprovante): void {
    this.avisos.ok(`${comprovante.meio === 'PIX' ? 'Pix' : 'Transferência'} de ${emReais(comprovante.valor)} enviado`);
    this.comprovante.set(comprovante);
    const cliente = this.clienteAtual.atual();
    if (cliente) {
      this.carregarContas(cliente.id);
    }
  }

  private carregar(clienteId: number): void {
    this.carregarContas(clienteId);
  }

  private carregarContas(clienteId: number): void {
    this.api.listarContas(clienteId).subscribe({
      next: (contas) => {
        this.contas.set(contas);
        const primeira = contas.find((conta) => conta.status === 'ATIVA');
        const valida = (id: number) => contas.some((conta) => conta.id === id && conta.status === 'ATIVA');
        if (primeira) {
          if (!valida(this.pix.origemId)) this.pix.origemId = primeira.id;
          if (!valida(this.transferencia.origemId)) this.transferencia.origemId = primeira.id;
          if (!valida(this.novaChave.contaId)) this.novaChave.contaId = primeira.id;
        }
        // As chaves são separadas em "minhas" e "de outros" a partir das contas do cliente.
        this.carregarChaves();
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  private carregarChaves(): void {
    this.api.listarChaves().subscribe({
      next: (chaves) => {
        const minhas = new Set(this.contas().map((conta) => conta.id));
        this.minhasChaves.set(chaves.filter((chave) => minhas.has(chave.contaId)));
        this.sugestoes.set(
          chaves.filter((chave) => !minhas.has(chave.contaId) && chave.tipo !== 'ALEATORIA').slice(0, 6),
        );
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }
}
