import { CurrencyPipe } from '@angular/common';
import { Component, computed, input, signal } from '@angular/core';
import { FluxoMensal } from '../models';
import { emReaisCompacto, nomeDoMes } from './formatos';

// Área de desenho (o SVG escala com a largura do card; as proporções ficam fixas).
const LARGURA = 520;
const ALTURA = 240;
const MARGEM = { topo: 12, direita: 8, base: 28, esquerda: 52 };
const LARGURA_MAXIMA_BARRA = 24;
const ESPACO_ENTRE_BARRAS = 2;
const RAIO = 4;

interface Coluna {
  mes: string;
  rotulo: string;
  centro: number;
  entradas: string;
  saidas: string;
  topo: number;
  dados: FluxoMensal;
}

/** Arredonda o passo do eixo para 1, 2, 2,5 ou 5 vezes uma potência de 10. */
function passoRedondo(bruto: number): number {
  const potencia = Math.pow(10, Math.floor(Math.log10(bruto)));
  const normalizado = bruto / potencia;
  const passo = [1, 2, 2.5, 5, 10].find((candidato) => candidato >= normalizado) ?? 10;
  return passo * potencia;
}

/**
 * Coluna com a ponta de dados arredondada (4px) e a base reta, crescendo da
 * linha de base. x/largura em unidades do SVG.
 */
function caminhoColuna(x: number, largura: number, topo: number, base: number): string {
  const altura = base - topo;
  if (altura <= 0) {
    return '';
  }
  const r = Math.min(RAIO, altura, largura / 2);
  return [
    `M${x},${base}`,
    `V${topo + r}`,
    `Q${x},${topo} ${x + r},${topo}`,
    `H${x + largura - r}`,
    `Q${x + largura},${topo} ${x + largura},${topo + r}`,
    `V${base}`,
    'Z',
  ].join(' ');
}

/**
 * Entradas x saídas por mês (colunas agrupadas, um único eixo em reais).
 * Duas séries: legenda sempre visível, dica ao passar o mouse e a opção de
 * ver os mesmos números numa tabela.
 */
@Component({
  selector: 'app-grafico-fluxo',
  imports: [CurrencyPipe],
  template: `
    <div class="grafico">
      <div class="conta-topo" style="margin-bottom: 8px">
        <ul class="legenda">
          <li><span class="amostra serie-1"></span>Entradas</li>
          <li><span class="amostra serie-2"></span>Saídas</li>
        </ul>
        <button type="button" class="fantasma pequeno" (click)="emTabela.set(!emTabela())">
          {{ emTabela() ? 'Ver gráfico' : 'Ver tabela' }}
        </button>
      </div>

      @if (emTabela()) {
        <div class="tabela-container">
          <table>
            <thead>
              <tr>
                <th scope="col">Mês</th>
                <th scope="col" class="numero">Entradas</th>
                <th scope="col" class="numero">Saídas</th>
                <th scope="col" class="numero">Resultado</th>
              </tr>
            </thead>
            <tbody>
              @for (item of fluxo(); track item.mes) {
                <tr>
                  <td>{{ nomeDoMes(item.mes) }}</td>
                  <td class="numero">{{ item.entradas | currency }}</td>
                  <td class="numero">{{ item.saidas | currency }}</td>
                  <td class="numero">{{ item.resultado | currency }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div style="position: relative" (mouseleave)="ativo.set(null)">
          <svg
            [attr.viewBox]="'0 0 ' + largura + ' ' + altura"
            role="img"
            [attr.aria-label]="descricao()"
          >
            @for (tick of eixo().ticks; track tick.valor) {
              <line
                [class]="tick.valor === 0 ? 'grafico-eixo' : 'grafico-grade'"
                [attr.x1]="margem.esquerda"
                [attr.x2]="largura - margem.direita"
                [attr.y1]="tick.y"
                [attr.y2]="tick.y"
              />
              <text class="grafico-texto" [attr.x]="margem.esquerda - 8" [attr.y]="tick.y + 4" text-anchor="end">
                {{ tick.rotulo }}
              </text>
            }

            @for (coluna of colunas(); track coluna.mes; let i = $index) {
              <g [style.opacity]="ativo() === null || ativo() === i ? 1 : 0.4" style="transition: opacity 0.15s">
                <path [attr.d]="coluna.entradas" fill="var(--serie-1)" />
                <path [attr.d]="coluna.saidas" fill="var(--serie-2)" />
              </g>
              <text class="grafico-texto" [attr.x]="coluna.centro" [attr.y]="altura - 8" text-anchor="middle">
                {{ coluna.rotulo }}
              </text>
              <!-- Área de hover: a faixa inteira do mês, maior que as colunas. -->
              <rect
                [attr.x]="coluna.centro - faixa() / 2"
                [attr.y]="margem.topo"
                [attr.width]="faixa()"
                [attr.height]="base - margem.topo"
                fill="transparent"
                (mouseenter)="ativo.set(i)"
              />
            }
          </svg>

          @if (colunaAtiva(); as coluna) {
            <div
              class="dica"
              [style.left.%]="(coluna.centro / largura) * 100"
              [style.top.%]="(coluna.topo / altura) * 100"
              style="margin-top: -10px"
            >
              <strong>{{ nomeDoMes(coluna.mes) }}</strong>
              <div>
                <span><span class="amostra serie-1"></span>Entradas</span>
                <span class="valor">{{ coluna.dados.entradas | currency }}</span>
              </div>
              <div>
                <span><span class="amostra serie-2"></span>Saídas</span>
                <span class="valor">{{ coluna.dados.saidas | currency }}</span>
              </div>
              <div style="margin-top: 6px; padding-top: 6px; border-top: 1px solid var(--borda)">
                <span>Resultado</span>
                <span class="valor">{{ coluna.dados.resultado | currency }}</span>
              </div>
            </div>
          }
        </div>
      }
    </div>
  `,
})
export class GraficoFluxo {
  readonly fluxo = input.required<FluxoMensal[]>();

  protected readonly largura = LARGURA;
  protected readonly altura = ALTURA;
  protected readonly margem = MARGEM;
  protected readonly base = ALTURA - MARGEM.base;
  protected readonly nomeDoMes = nomeDoMes;

  protected readonly ativo = signal<number | null>(null);
  protected readonly emTabela = signal(false);

  protected readonly faixa = computed(
    () => (LARGURA - MARGEM.esquerda - MARGEM.direita) / Math.max(this.fluxo().length, 1),
  );

  /** Eixo Y em reais, começando do zero, com 4 intervalos de valor redondo. */
  protected readonly eixo = computed(() => {
    const maior = Math.max(...this.fluxo().flatMap((item) => [item.entradas, item.saidas]), 1);
    const passo = passoRedondo(maior / 4);
    const topoEscala = Math.ceil(maior / passo) * passo;
    const ticks = [];
    for (let valor = 0; valor <= topoEscala + passo / 2; valor += passo) {
      ticks.push({ valor, y: this.y(valor, topoEscala), rotulo: emReaisCompacto(valor) });
    }
    return { topoEscala, ticks };
  });

  protected readonly colunas = computed<Coluna[]>(() => {
    const faixa = this.faixa();
    const larguraBarra = Math.min(LARGURA_MAXIMA_BARRA, (faixa * 0.6 - ESPACO_ENTRE_BARRAS) / 2);
    const { topoEscala } = this.eixo();

    return this.fluxo().map((item, i) => {
      const centro = MARGEM.esquerda + faixa * i + faixa / 2;
      const yEntradas = this.y(item.entradas, topoEscala);
      const ySaidas = this.y(item.saidas, topoEscala);
      return {
        mes: item.mes,
        rotulo: nomeDoMes(item.mes, true),
        centro,
        entradas: caminhoColuna(centro - ESPACO_ENTRE_BARRAS / 2 - larguraBarra, larguraBarra, yEntradas, this.base),
        saidas: caminhoColuna(centro + ESPACO_ENTRE_BARRAS / 2, larguraBarra, ySaidas, this.base),
        topo: Math.min(yEntradas, ySaidas),
        dados: item,
      };
    });
  });

  protected readonly colunaAtiva = computed(() => {
    const indice = this.ativo();
    return indice === null ? null : this.colunas()[indice];
  });

  protected readonly descricao = computed(
    () =>
      'Entradas e saídas por mês: ' +
      this.fluxo()
        .map((item) => `${nomeDoMes(item.mes)}, entradas ${item.entradas} e saídas ${item.saidas} reais`)
        .join('; '),
  );

  private y(valor: number, topoEscala: number): number {
    const alturaUtil = this.base - MARGEM.topo;
    return this.base - (valor / topoEscala) * alturaUtil;
  }
}
