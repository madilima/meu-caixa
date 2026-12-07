import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../../api.service';
import { Cliente } from '../../models';
import { Avisos, PainelAvisos } from '../../shared/avisos';
import { ClienteAtual } from '../../shared/cliente-atual';
import { emCpf, iniciais } from '../../shared/formatos';
import { Icone } from '../../shared/icone';

/** Página /clientes: cadastro de clientes e troca do cliente acessado. */
@Component({
  imports: [DatePipe, FormsModule, Icone, PainelAvisos],
  selector: 'app-clientes',
  templateUrl: './clientes.html',
})
export class Clientes {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  protected readonly clienteAtual = inject(ClienteAtual);

  protected readonly avisos = new Avisos();
  protected readonly emCpf = emCpf;
  protected readonly iniciais = iniciais;
  protected readonly formularioAberto = signal(false);
  protected novo = { nome: '', cpf: '', email: '' };

  protected cadastrar(): void {
    this.api.incluirCliente(this.novo).subscribe({
      next: (cliente) => {
        this.avisos.ok(`${cliente.nome} cadastrado(a). Agora abra a primeira conta.`);
        this.novo = { nome: '', cpf: '', email: '' };
        this.formularioAberto.set(false);
        this.clienteAtual.escolher(cliente.id);
        this.clienteAtual.recarregar(cliente.id);
      },
      error: (erro) => this.avisos.falha(erro),
    });
  }

  protected acessar(cliente: Cliente): void {
    this.clienteAtual.escolher(cliente.id);
    this.router.navigateByUrl('/painel');
  }
}
