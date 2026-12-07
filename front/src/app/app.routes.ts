import { Routes } from '@angular/router';
import { Clientes } from './pages/clientes/clientes';
import { Contas } from './pages/contas/contas';
import { Gastos } from './pages/gastos/gastos';
import { Investimentos } from './pages/investimentos/investimentos';
import { Painel } from './pages/painel/painel';
import { Transferir } from './pages/transferir/transferir';

// As páginas vão no bundle principal (são poucas e pequenas). Assim a navegação pelo
// menu nunca depende de baixar um arquivo novo do servidor no momento do clique.
export const routes: Routes = [
  { path: '', redirectTo: 'painel', pathMatch: 'full' },
  { path: 'painel', title: 'Painel | Meu Caixa', component: Painel },
  { path: 'contas', title: 'Contas e extrato | Meu Caixa', component: Contas },
  { path: 'transferir', title: 'Pix e transferências | Meu Caixa', component: Transferir },
  { path: 'investimentos', title: 'Investimentos | Meu Caixa', component: Investimentos },
  { path: 'gastos', title: 'Gastos | Meu Caixa', component: Gastos },
  { path: 'clientes', title: 'Clientes | Meu Caixa', component: Clientes },
  { path: '**', redirectTo: 'painel' },
];
