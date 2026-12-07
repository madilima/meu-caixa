// Formatação para usar dentro de textos no TypeScript (ex.: mensagens de sucesso).
// Nos templates, prefira os pipes "currency", "date" e "percent".

/** 2.5 -> "R$ 2,50" */
export function emReais(valor: number): string {
  return valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

/** Valor compacto para eixos de gráfico: 1500 -> "1,5 mil", 12000 -> "12 mil". */
export function emReaisCompacto(valor: number): string {
  if (Math.abs(valor) >= 1000) {
    return `${(valor / 1000).toLocaleString('pt-BR', { maximumFractionDigits: 1 })} mil`;
  }
  return valor.toLocaleString('pt-BR', { maximumFractionDigits: 0 });
}

/** "52998224725" -> "529.982.247-25" */
export function emCpf(cpf: string): string {
  return cpf.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, '$1.$2.$3-$4');
}

/** Data local no formato da API: "2026-11-15" (sem passar por UTC). */
export function dataIso(data: Date): string {
  const ano = data.getFullYear();
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${ano}-${mes}-${dia}`;
}

/** "2026-11" -> "novembro de 2026"; com curto: "nov". */
export function nomeDoMes(mesIso: string, curto = false): string {
  const [ano, mes] = mesIso.split('-').map(Number);
  const data = new Date(ano, mes - 1, 1);
  if (curto) {
    return data.toLocaleDateString('pt-BR', { month: 'short' }).replace('.', '');
  }
  return data.toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' });
}

/** "Ana Souza" -> "AS", usado no avatar. */
export function iniciais(nome: string): string {
  const partes = nome.trim().split(/\s+/);
  const primeira = partes[0]?.[0] ?? '';
  const ultima = partes.length > 1 ? partes[partes.length - 1][0] : '';
  return (primeira + ultima).toUpperCase();
}
