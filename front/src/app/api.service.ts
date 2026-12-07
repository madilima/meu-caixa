import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import {
  Categoria,
  ChavePix,
  Cliente,
  Comprovante,
  ConsultaChave,
  Conta,
  Extrato,
  Gastos,
  Investimento,
  Lancamento,
  Produto,
  ProdutoInvestimento,
  ResumoCliente,
  Simulacao,
  StatusInvestimento,
  TipoChavePix,
  TipoConta,
} from './models';

const API_URL = 'http://localhost:8080';

/** Monta a query string só com os filtros preenchidos (ignora vazios). */
function parametros(filtros: Record<string, string | number | null | undefined>): HttpParams {
  let params = new HttpParams();
  for (const [campo, valor] of Object.entries(filtros)) {
    const texto = String(valor ?? '').trim();
    if (texto) {
      params = params.set(campo, texto);
    }
  }
  return params;
}

/** Todas as chamadas HTTP ao back-end ficam aqui; as páginas não usam o HttpClient direto. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // ---------- Clientes e relatórios ----------

  listarClientes() {
    return this.http.get<Cliente[]>(`${API_URL}/clientes`);
  }

  incluirCliente(cliente: Pick<Cliente, 'nome' | 'cpf' | 'email'>) {
    return this.http.post<Cliente>(`${API_URL}/clientes`, cliente);
  }

  resumo(clienteId: number) {
    return this.http.get<ResumoCliente>(`${API_URL}/clientes/${clienteId}/resumo`);
  }

  /** mes no formato "2026-11". */
  gastos(clienteId: number, mes: string) {
    return this.http.get<Gastos>(`${API_URL}/clientes/${clienteId}/gastos`, {
      params: parametros({ mes }),
    });
  }

  // ---------- Contas ----------

  listarContas(clienteId: number) {
    return this.http.get<Conta[]>(`${API_URL}/contas`, { params: parametros({ clienteId }) });
  }

  abrirConta(clienteId: number, tipo: TipoConta, limite: number | null) {
    return this.http.post<Conta>(`${API_URL}/contas`, { clienteId, tipo, limite });
  }

  /** inicio e fim no formato "2026-11-01". */
  extrato(contaId: number, inicio: string, fim: string) {
    return this.http.get<Extrato>(`${API_URL}/contas/${contaId}/extrato`, {
      params: parametros({ inicio, fim }),
    });
  }

  depositar(contaId: number, valor: number, descricao: string) {
    return this.http.post<Lancamento>(`${API_URL}/contas/${contaId}/depositos`, { valor, descricao });
  }

  sacar(contaId: number, valor: number) {
    return this.http.post<Lancamento>(`${API_URL}/contas/${contaId}/saques`, { valor });
  }

  pagar(contaId: number, descricao: string, valor: number, categoria: Categoria) {
    return this.http.post<Lancamento>(`${API_URL}/contas/${contaId}/pagamentos`, {
      descricao,
      valor,
      categoria,
    });
  }

  alterarLimite(contaId: number, limite: number) {
    return this.http.patch<Conta>(`${API_URL}/contas/${contaId}/limite`, { limite });
  }

  encerrarConta(contaId: number) {
    return this.http.patch<Conta>(`${API_URL}/contas/${contaId}/encerrar`, {});
  }

  // ---------- Pix e transferências ----------

  transferir(dados: {
    contaOrigemId: number;
    agencia: string;
    numero: string;
    valor: number;
    descricao: string;
    categoria: Categoria | null;
  }) {
    return this.http.post<Comprovante>(`${API_URL}/transferencias`, dados);
  }

  enviarPix(dados: {
    contaOrigemId: number;
    chave: string;
    valor: number;
    descricao: string;
    categoria: Categoria | null;
  }) {
    return this.http.post<Comprovante>(`${API_URL}/pix`, dados);
  }

  consultarChave(chave: string) {
    return this.http.get<ConsultaChave>(`${API_URL}/pix/chaves/consulta`, {
      params: parametros({ chave }),
    });
  }

  /** Sem cliente, lista as chaves de todos (usado nas sugestões de destinatário). */
  listarChaves(clienteId?: number) {
    return this.http.get<ChavePix[]>(`${API_URL}/pix/chaves`, { params: parametros({ clienteId }) });
  }

  cadastrarChave(contaId: number, tipo: TipoChavePix, valor: string) {
    return this.http.post<ChavePix>(`${API_URL}/pix/chaves`, { contaId, tipo, valor });
  }

  excluirChave(id: number) {
    return this.http.delete<void>(`${API_URL}/pix/chaves/${id}`);
  }

  // ---------- Investimentos ----------

  produtos() {
    return this.http.get<Produto[]>(`${API_URL}/investimentos/produtos`);
  }

  simular(produto: ProdutoInvestimento, valor: number, dias: number) {
    return this.http.get<Simulacao>(`${API_URL}/investimentos/simulacao`, {
      params: parametros({ produto, valor, dias }),
    });
  }

  listarInvestimentos(clienteId: number, status: '' | StatusInvestimento) {
    return this.http.get<Investimento[]>(`${API_URL}/investimentos`, {
      params: parametros({ clienteId, status }),
    });
  }

  aplicar(contaId: number, produto: ProdutoInvestimento, valor: number) {
    return this.http.post<Investimento>(`${API_URL}/investimentos`, { contaId, produto, valor });
  }

  resgatar(id: number) {
    return this.http.patch<Investimento>(`${API_URL}/investimentos/${id}/resgatar`, {});
  }
}
