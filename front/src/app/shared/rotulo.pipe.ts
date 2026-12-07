import { Pipe, PipeTransform } from '@angular/core';

const ROTULOS: Record<string, string> = {
  CORRENTE: 'Corrente',
  POUPANCA: 'Poupança',
  ATIVA: 'Ativa',
  ENCERRADA: 'Encerrada',
  ATIVO: 'Ativo',
  RESGATADO: 'Resgatado',
  DEPOSITO: 'Depósito',
  SAQUE: 'Saque',
  PAGAMENTO: 'Pagamento',
  TRANSFERENCIA_ENVIADA: 'Transferência enviada',
  TRANSFERENCIA_RECEBIDA: 'Transferência recebida',
  PIX_ENVIADO: 'Pix enviado',
  PIX_RECEBIDO: 'Pix recebido',
  APLICACAO: 'Aplicação',
  RESGATE: 'Resgate',
  ALIMENTACAO: 'Alimentação',
  MORADIA: 'Moradia',
  TRANSPORTE: 'Transporte',
  SAUDE: 'Saúde',
  EDUCACAO: 'Educação',
  LAZER: 'Lazer',
  COMPRAS: 'Compras',
  CONTAS: 'Contas e serviços',
  OUTROS: 'Outros',
  RECEITA: 'Receita',
  TRANSFERENCIA: 'Entre minhas contas',
  INVESTIMENTO: 'Investimentos',
  CPF: 'CPF',
  EMAIL: 'E-mail',
  TELEFONE: 'Celular',
  ALEATORIA: 'Aleatória',
  PIX: 'Pix',
};

/** Traduz os valores dos enums da API para texto de tela: {{ 'PIX_ENVIADO' | rotulo }} -> "Pix enviado". */
@Pipe({ name: 'rotulo' })
export class RotuloPipe implements PipeTransform {
  transform(valor: string): string {
    return ROTULOS[valor] ?? valor;
  }
}
