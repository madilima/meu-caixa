// Tipos que espelham os JSONs da API (os records *Response do back-end).
// Datas chegam como texto ISO ("2026-11-15" ou "2026-11-15T14:00:00").

export type TipoConta = 'CORRENTE' | 'POUPANCA';
export type StatusConta = 'ATIVA' | 'ENCERRADA';
export type Natureza = 'CREDITO' | 'DEBITO';
export type TipoLancamento =
  | 'DEPOSITO'
  | 'SAQUE'
  | 'PAGAMENTO'
  | 'TRANSFERENCIA_ENVIADA'
  | 'TRANSFERENCIA_RECEBIDA'
  | 'PIX_ENVIADO'
  | 'PIX_RECEBIDO'
  | 'APLICACAO'
  | 'RESGATE';
export type Categoria =
  | 'ALIMENTACAO'
  | 'MORADIA'
  | 'TRANSPORTE'
  | 'SAUDE'
  | 'EDUCACAO'
  | 'LAZER'
  | 'COMPRAS'
  | 'CONTAS'
  | 'OUTROS'
  | 'RECEITA'
  | 'TRANSFERENCIA'
  | 'INVESTIMENTO';
export type TipoChavePix = 'CPF' | 'EMAIL' | 'TELEFONE' | 'ALEATORIA';
export type ProdutoInvestimento =
  | 'CDB_LIQUIDEZ_DIARIA'
  | 'TESOURO_SELIC'
  | 'LCI_90'
  | 'CDB_PREFIXADO_1_ANO';
export type StatusInvestimento = 'ATIVO' | 'RESGATADO';
export type MeioTransferencia = 'PIX' | 'TRANSFERENCIA';

/** Categorias que o usuário pode escolher num pagamento ou Pix (as de despesa). */
export const CATEGORIAS_DESPESA: Categoria[] = [
  'ALIMENTACAO',
  'MORADIA',
  'TRANSPORTE',
  'SAUDE',
  'EDUCACAO',
  'LAZER',
  'COMPRAS',
  'CONTAS',
  'OUTROS',
];

export interface Cliente {
  id: number;
  nome: string;
  cpf: string;
  email: string;
  dataCadastro: string;
}

export interface Conta {
  id: number;
  agencia: string;
  numero: string;
  tipo: TipoConta;
  titularId: number;
  titularNome: string;
  saldo: number;
  limite: number;
  saldoDisponivel: number;
  status: StatusConta;
  dataAbertura: string;
}

export interface Lancamento {
  id: number;
  contaId: number;
  contaNumero: string;
  tipo: TipoLancamento;
  natureza: Natureza;
  valor: number;
  saldoApos: number;
  dataHora: string;
  descricao: string;
  categoria: Categoria;
  contraparte: string | null;
  codigoOperacao: string;
}

export interface Extrato {
  conta: Conta;
  inicio: string;
  fim: string;
  totalEntradas: number;
  totalSaidas: number;
  lancamentos: Lancamento[];
}

export interface Comprovante {
  codigo: string;
  meio: MeioTransferencia;
  valor: number;
  dataHora: string;
  descricao: string;
  categoria: Categoria;
  origemNome: string;
  origemConta: string;
  destinoNome: string;
  destinoConta: string;
  saldoAposEnvio: number;
}

export interface ChavePix {
  id: number;
  tipo: TipoChavePix;
  valor: string;
  contaId: number;
  contaNumero: string;
  contaTipo: TipoConta;
  dataCriacao: string;
}

export interface ConsultaChave {
  chave: string;
  tipo: TipoChavePix;
  contaId: number;
  titularNome: string;
  titularCpf: string;
  agencia: string;
  numero: string;
  contaTipo: TipoConta;
}

export interface Produto {
  codigo: ProdutoInvestimento;
  nome: string;
  descricao: string;
  taxaAnual: number;
  carenciaDias: number;
  isentoIr: boolean;
  valorMinimo: number;
}

export interface Simulacao {
  produto: ProdutoInvestimento;
  valorAplicado: number;
  dias: number;
  rendimentoBruto: number;
  aliquotaIr: number;
  imposto: number;
  valorLiquido: number;
}

export interface Investimento {
  id: number;
  contaId: number;
  contaNumero: string;
  produto: ProdutoInvestimento;
  produtoNome: string;
  taxaAnual: number;
  valorAplicado: number;
  dataAplicacao: string;
  dataLiberacao: string;
  liberado: boolean;
  status: StatusInvestimento;
  diasAplicados: number;
  rendimentoBruto: number;
  aliquotaIr: number;
  imposto: number;
  valorLiquido: number;
  dataResgate: string | null;
}

export interface GastoCategoria {
  categoria: Categoria;
  nome: string;
  valor: number;
  percentual: number;
}

/** mes no formato "2026-11". */
export interface FluxoMensal {
  mes: string;
  entradas: number;
  saidas: number;
  resultado: number;
}

export interface Gastos {
  mes: string;
  total: number;
  totalMesAnterior: number;
  variacao: number | null;
  categorias: GastoCategoria[];
  maioresGastos: Lancamento[];
}

export interface ResumoCliente {
  cliente: Cliente;
  contas: Conta[];
  saldoEmContas: number;
  investido: number;
  patrimonio: number;
  mesAtual: FluxoMensal;
  fluxoMensal: FluxoMensal[];
  gastosDoMes: GastoCategoria[];
  ultimosLancamentos: Lancamento[];
}
