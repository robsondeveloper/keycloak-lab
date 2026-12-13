import { Component, computed, input } from '@angular/core';
import { Claims } from '../../../core/api/modelos';
import { formatarData } from '../../../core/util/formatos';
import { CLAIMS_DE_DATA, EXPLICACAO_CLAIMS } from '../../../core/util/jwt';

interface LinhaClaim {
  nome: string;
  valor: string;
  data: string | null;
  explicacao: string | null;
  destaque: boolean;
}

/** Tabela de claims de um token: nome, valor e o que o claim significa. */
@Component({
  selector: 'app-tabela-claims',
  template: `
    <div class="rolagem-x">
      <table class="tabela">
        @if (legenda()) {
          <caption>
            {{
              legenda()
            }}
          </caption>
        }
        <thead>
          <tr>
            <th scope="col">Claim</th>
            <th scope="col">Valor</th>
            <th scope="col">Significado</th>
          </tr>
        </thead>
        <tbody>
          @for (linha of linhas(); track linha.nome) {
            <tr [class.destaque]="linha.destaque">
              <th scope="row">
                <code>{{ linha.nome }}</code>
              </th>
              <td>
                <code class="valor">{{ linha.valor }}</code>
                @if (linha.data) {
                  <span class="data">{{ linha.data }}</span>
                }
              </td>
              <td class="explicacao">{{ linha.explicacao ?? '' }}</td>
            </tr>
          } @empty {
            <tr>
              <td colspan="3" class="fraco">Sem claims.</td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: `
    :host {
      display: block;
      min-width: 0;
    }
    .tabela {
      font-size: 0.82rem;
    }
    caption {
      text-align: left;
      font-weight: 650;
      padding-bottom: 6px;
    }
    th[scope='row'] {
      white-space: nowrap;
      font-weight: 600;
    }
    .valor {
      word-break: break-word;
      white-space: pre-wrap;
    }
    .data {
      display: block;
      color: var(--tinta-3);
      font-size: 0.76rem;
    }
    .explicacao {
      color: var(--tinta-2);
      min-width: 16ch;
    }
    .destaque {
      background: color-mix(in srgb, var(--cor-tipo) 9%, white);
    }
  `,
})
export class TabelaClaims {
  readonly claims = input.required<Claims | null>();
  readonly legenda = input<string>();
  /** Claims para destacar (ex.: aud e realm_access depois de mudar um papel). */
  readonly destaque = input<readonly string[]>([]);

  protected readonly linhas = computed<LinhaClaim[]>(() => {
    const claims = this.claims() ?? {};
    const destaques = new Set(this.destaque());
    return Object.entries(claims).map(([nome, valor]) => ({
      nome,
      valor: typeof valor === 'string' ? valor : JSON.stringify(valor),
      data: CLAIMS_DE_DATA.has(nome) && typeof valor === 'number' ? formatarData(valor) : null,
      explicacao: EXPLICACAO_CLAIMS[nome] ?? null,
      destaque: destaques.has(nome),
    }));
  });
}
