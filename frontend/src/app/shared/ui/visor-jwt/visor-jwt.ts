import { Component, computed, input } from '@angular/core';
import { partesJwt } from '../../../core/util/jwt';
import { BotaoCopiar } from '../botao-copiar/botao-copiar';

/** Mostra um JWT com as três partes coloridas (cabeçalho . payload . assinatura). */
@Component({
  selector: 'app-visor-jwt',
  imports: [BotaoCopiar],
  template: `
    <div class="topo">
      <span class="rotulo">{{ rotulo() }}</span>
      @if (partes()) {
        <span class="legenda" aria-hidden="true">
          <span class="c">cabeçalho</span> . <span class="p">payload</span> .
          <span class="a">assinatura</span>
        </span>
      }
      <app-botao-copiar [texto]="token()" [rotulo]="'Copiar ' + rotulo()" />
    </div>
    @if (partes(); as p) {
      <code
        class="jwt"
        role="region"
        tabindex="0"
        [attr.aria-label]="rotulo() + ': JWT com cabeçalho, payload e assinatura'"
        ><span class="c">{{ p.cabecalho }}</span
        >.<span class="p">{{ p.payload }}</span
        >.<span class="a">{{ p.assinatura }}</span></code
      >
    } @else {
      <code class="jwt" role="region" tabindex="0" [attr.aria-label]="rotulo() + ': token'">{{
        token()
      }}</code>
    }
  `,
  styles: `
    :host {
      display: grid;
      gap: 4px;
      min-width: 0;
    }
    .topo {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 10px;
    }
    .rotulo {
      font-size: 0.74rem;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: var(--tinta-3);
      font-weight: 650;
    }
    .legenda {
      font-family: var(--fonte-mono);
      font-size: 0.72rem;
      margin-right: auto;
    }
    .jwt {
      display: block;
      padding: 8px 10px;
      border-radius: var(--raio);
      background: var(--superficie-2);
      font-size: 0.76rem;
      line-height: 1.5;
      word-break: break-all;
      max-height: 9.5em;
      overflow: auto;
    }
    .c {
      color: #b42318;
    }
    .p {
      color: #6d28d9;
    }
    .a {
      color: #0d6c86;
    }
  `,
})
export class VisorJwt {
  readonly token = input.required<string>();
  readonly rotulo = input('token');

  protected readonly partes = computed(() => partesJwt(this.token()));
}
