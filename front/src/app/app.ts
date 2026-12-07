import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ClienteAtual } from './shared/cliente-atual';
import { Icone, NomeIcone } from './shared/icone';
import { Logo } from './shared/logo';
import { TemaService } from './shared/tema';

interface ItemMenu {
  rota: string;
  rotulo: string;
  icone: NomeIcone;
}

/** Layout fixo: menu lateral (com o cliente escolhido) + área onde cada página é desenhada. */
@Component({
  imports: [Icone, Logo, RouterLink, RouterLinkActive, RouterOutlet],
  selector: 'app-root',
  styles: `
    .layout { display: grid; grid-template-columns: 252px 1fr; min-height: 100vh; }
    .menu {
      position: sticky; top: 0; height: 100vh; display: flex; flex-direction: column; gap: 22px;
      padding: 20px 16px; background: var(--menu-fundo); color: var(--menu-texto);
    }
    .marca { display: flex; align-items: center; gap: 12px; padding: 4px 8px; text-decoration: none; }
    .marca app-logo { color: var(--destaque); }
    .marca-nome { display: flex; flex-direction: column; line-height: 1.2; }
    .marca-nome strong { color: var(--menu-ativo); font-family: var(--fonte-marca); font-size: 18px; font-weight: 600; white-space: nowrap; }
    .marca-nome small { color: var(--menu-texto); font-size: 12px; }
    .menu-rotulo {
      margin: 0 0 8px; padding: 0 12px; font-size: 11px; font-weight: 600;
      letter-spacing: 0.06em; text-transform: uppercase; color: var(--menu-rotulo);
    }
    .cliente { padding: 0 4px; }
    .cliente select {
      width: 100%; border-color: transparent; background: var(--menu-rodape-fundo);
      color: var(--menu-ativo); box-shadow: none; cursor: pointer;
    }
    .cliente select option { color: initial; }
    .cliente-erro { margin: 0; padding: 0 8px; font-size: 12px; color: #f2a19a; }
    nav { display: flex; flex-direction: column; gap: 2px; }
    nav a {
      display: flex; align-items: center; gap: 12px; padding: 9px 12px; border-radius: 8px;
      color: var(--menu-texto); font-weight: 500; text-decoration: none; transition: background 0.15s, color 0.15s;
    }
    nav a:hover { background: var(--menu-item-hover); color: var(--menu-ativo); }
    nav a.ativo { background: var(--menu-item-ativo); color: var(--menu-ativo); }
    nav a.ativo app-icone { color: var(--menu-icone-ativo); }
    .menu-base { display: flex; flex-direction: column; gap: 12px; margin-top: auto; }
    .menu-rodape { padding: 12px; border-radius: 10px; background: var(--menu-rodape-fundo); font-size: 12px; line-height: 1.5; }
    .menu-rodape strong { display: block; color: var(--menu-ativo); font-weight: 500; }
    .tema { display: flex; gap: 2px; padding: 3px; border-radius: var(--raio-pequeno); background: var(--menu-rodape-fundo); }
    .tema button {
      flex: 1; height: 30px; padding: 0 10px; border: none; background: transparent;
      color: var(--menu-texto); box-shadow: none; font-size: 13px; font-weight: 500;
    }
    .tema button:hover { background: var(--menu-item-hover); color: var(--menu-ativo); }
    .tema button.ativo { background: var(--menu-item-ativo); color: var(--menu-ativo); }
    .tema button.ativo app-icone { color: var(--menu-icone-ativo); }
    .conteudo { min-width: 0; padding: 32px 40px 48px; }
    .conteudo-interno { max-width: 1200px; margin: 0 auto; }

    /* Telas estreitas: o menu vira uma barra no topo com rolagem horizontal. */
    @media (max-width: 900px) {
      .layout { grid-template-columns: 1fr; }
      .menu { z-index: 10; height: auto; flex-direction: row; align-items: center; gap: 12px; padding: 12px 16px; overflow-x: auto; }
      .marca-nome small, .menu-rotulo, .menu-rodape, .tema-nome { display: none; }
      .cliente select { width: 160px; }
      .menu-base { margin: 0 0 0 auto; }
      nav { flex-direction: row; }
      nav a { white-space: nowrap; }
      .conteudo { padding: 24px 16px 40px; }
    }
  `,
  template: `
    <div class="layout">
      <aside class="menu">
        <a class="marca" routerLink="/painel" aria-label="Meu Caixa — painel">
          <app-logo [tamanho]="38" />
          <span class="marca-nome">
            <strong>Meu Caixa</strong>
            <small>Banco digital</small>
          </span>
        </a>

        <div class="cliente">
          <label class="menu-rotulo" for="cliente-atual">Acessando como</label>
          @if (clienteAtual.erro()) {
            <p class="cliente-erro">{{ clienteAtual.erro() }}</p>
          } @else {
            <select
              id="cliente-atual"
              [value]="clienteAtual.atual()?.id ?? ''"
              (change)="clienteAtual.escolher(+$any($event.target).value)"
            >
              @for (cliente of clienteAtual.clientes(); track cliente.id) {
                <option [value]="cliente.id" [selected]="cliente.id === clienteAtual.atual()?.id">
                  {{ cliente.nome }}
                </option>
              }
            </select>
          }
        </div>

        <div>
          <p class="menu-rotulo">Menu</p>
          <nav>
            @for (item of menu; track item.rota) {
              <a [routerLink]="item.rota" routerLinkActive="ativo">
                <app-icone [nome]="item.icone" />
                {{ item.rotulo }}
              </a>
            }
          </nav>
        </div>

        <div class="menu-base">
          <div class="menu-rodape">
            <strong>Limites do Pix</strong>
            R$ 1.000 por Pix das 20h às 6h · R$ 5.000 por dia
          </div>

          <div class="tema" role="group" aria-label="Tema da interface">
            <button
              type="button"
              [class.ativo]="tema.atual() === 'claro'"
              [attr.aria-pressed]="tema.atual() === 'claro'"
              (click)="tema.escolher('claro')"
            >
              <app-icone nome="sol" [tamanho]="16" />
              <span class="tema-nome">Claro</span>
            </button>
            <button
              type="button"
              [class.ativo]="tema.atual() === 'escuro'"
              [attr.aria-pressed]="tema.atual() === 'escuro'"
              (click)="tema.escolher('escuro')"
            >
              <app-icone nome="lua" [tamanho]="16" />
              <span class="tema-nome">Escuro</span>
            </button>
          </div>
        </div>
      </aside>

      <main class="conteudo">
        <div class="conteudo-interno">
          <router-outlet />
        </div>
      </main>
    </div>
  `,
})
export class App {
  protected readonly tema = inject(TemaService);
  protected readonly clienteAtual = inject(ClienteAtual);

  protected readonly menu: ItemMenu[] = [
    { rota: '/painel', rotulo: 'Painel', icone: 'painel' },
    { rota: '/contas', rotulo: 'Contas e extrato', icone: 'contas' },
    { rota: '/transferir', rotulo: 'Pix e transferências', icone: 'pix' },
    { rota: '/investimentos', rotulo: 'Investimentos', icone: 'investimentos' },
    { rota: '/gastos', rotulo: 'Gastos', icone: 'gastos' },
    { rota: '/clientes', rotulo: 'Clientes', icone: 'clientes' },
  ];
}
