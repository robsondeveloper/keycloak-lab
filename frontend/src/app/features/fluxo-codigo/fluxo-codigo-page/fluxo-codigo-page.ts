import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { FormField, form, pattern, required, submit } from '@angular/forms/signals';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import {
  Chamada,
  ClienteInterativo,
  InicioFluxo,
  NivelAcr,
  PromptOidc,
  ResultadoFluxo,
  SituacaoFluxo,
} from '../../../core/api/modelos';
import { TokensLab } from '../../../core/tokens/tokens-lab';
import { mensagemDeErro } from '../../../core/util/erros';
import { faixaStatus, formatarDuracao } from '../../../core/util/formatos';
import { desafioS256 } from '../../../core/util/jwt';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { TabelaClaims } from '../../../shared/ui/tabela-claims/tabela-claims';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { VisorJwt } from '../../../shared/ui/visor-jwt/visor-jwt';
import { FluxosApi } from '../fluxos-api';
import { explicarEtapa } from '../linha-tempo';

interface PedidoLogin {
  client: ClienteInterativo;
  escopo: string;
  prompt: PromptOidc | '';
  acr: NivelAcr | '';
}

const ROTULO_SITUACAO: Record<SituacaoFluxo, string> = {
  AGUARDANDO: 'aguardando o navegador',
  CONCLUIDO: 'concluído',
  ERRO: 'erro',
};

const CLAIMS_COMPARADOS = ['typ', 'aud', 'azp', 'nonce', 'acr', 'scope', 'sid', 'exp'];

@Component({
  selector: 'app-fluxo-codigo-page',
  imports: [
    PaginaCabecalho,
    TabelaEndpoints,
    FormField,
    BotaoCopiar,
    VisorJwt,
    TabelaClaims,
    RouterLink,
  ],
  templateUrl: './fluxo-codigo-page.html',
  styleUrl: './fluxo-codigo-page.scss',
  host: { class: 'pagina', 'data-tipo': 'oidc' },
})
export class FluxoCodigoPage {
  private readonly api = inject(FluxosApi);
  private readonly tokensLab = inject(TokensLab);
  private readonly router = inject(Router);

  /** Parâmetros de consulta: ?state= (volta do callback), ?erro=, ?client=, ?acr= (atalhos de outras páginas). */
  readonly state = input<string>();
  readonly erroCallback = input<string>(undefined, { alias: 'erro' });
  readonly client = input<string>();
  readonly acr = input<string>();

  protected readonly rotuloSituacao = ROTULO_SITUACAO;
  protected readonly formatarDuracao = formatarDuracao;
  protected readonly faixaStatus = faixaStatus;
  protected readonly explicarEtapa = explicarEtapa;

  protected readonly pedido = signal<PedidoLogin>({
    client: 'lab-spa',
    escopo: 'openid profile email',
    prompt: 'login',
    acr: '',
  });
  protected readonly pedidoForm = form(this.pedido, (p) => {
    required(p.escopo, { message: 'Informe ao menos o escopo openid' });
    pattern(p.escopo, /(^|\s)openid(\s|$)/, {
      message: 'Sem "openid" não é OIDC: não vem ID token',
    });
  });

  protected readonly inicio = signal<InicioFluxo | null>(null);
  protected readonly s256Confere = signal<boolean | null>(null);
  protected readonly parametros = computed(() => {
    const url = this.inicio()?.urlAutorizacao;
    if (!url) return [];
    return [...new URL(url).searchParams.entries()].map(([nome, valor]) => ({ nome, valor }));
  });

  protected readonly resultado = signal<ResultadoFluxo | null>(null);
  protected readonly linhaTempo = signal<Chamada[]>([]);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly comparacaoClaims = computed(() => {
    const r = this.resultado();
    if (!r?.claimsAccess) return [];
    const texto = (v: unknown) =>
      v === undefined ? '—' : typeof v === 'string' ? v : JSON.stringify(v);
    return CLAIMS_COMPARADOS.map((nome) => ({
      nome,
      access: texto(r.claimsAccess?.[nome]),
      id: texto(r.claimsId?.[nome]),
    }));
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /realms/lab/protocol/openid-connect/auth',
      cli: 'http://localhost:28400/realms/lab/protocol/openid-connect/auth?client_id=lab-spa&response_type=code&…',
      descricao: 'Aberto pelo navegador: tela de login. Devolve o code ao redirect_uri.',
    },
    {
      endpoint: 'GET /v1/fluxos/callback',
      cli: 'http://localhost:24400/v1/fluxos/callback?code=…&state=…&iss=…',
      descricao: 'Redirect URI do lab: o backend confere state e iss e troca o code.',
    },
    {
      endpoint: 'POST /realms/lab/protocol/openid-connect/token',
      cli: 'curl -X POST …/token -d grant_type=authorization_code -d code=… -d code_verifier=… -d client_id=lab-spa',
      descricao: 'Troca code + code_verifier por access, ID e refresh token.',
    },
  ];

  constructor() {
    // Volta do callback (?state=...): busca o resultado guardado no backend.
    effect(() => {
      const state = this.state();
      if (state) untracked(() => this.consultar(state));
    });
    // Atalhos de outras páginas (?client=lab-bff&acr=mfa).
    effect(() => {
      const client = this.client();
      const acr = this.acr();
      untracked(() =>
        this.pedido.update((p) => ({
          ...p,
          client: client === 'lab-bff' || client === 'lab-spa' ? client : p.client,
          acr: acr === 'senha' || acr === 'mfa' ? acr : p.acr,
          prompt: acr ? '' : p.prompt,
        })),
      );
    });
  }

  private async executar(acao: () => Promise<void>): Promise<void> {
    this.erro.set(null);
    this.aviso.set(null);
    this.ocupado.set(true);
    try {
      await acao();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }

  protected iniciar(evento: Event): void {
    evento.preventDefault();
    submit(this.pedidoForm, async () => {
      const p = this.pedido();
      await this.executar(async () => {
        this.s256Confere.set(null);
        const r = await firstValueFrom(
          this.api.iniciar({
            client: p.client,
            escopo: p.escopo.trim(),
            prompt: p.prompt || null,
            acr: p.acr || null,
          }),
        );
        this.inicio.set(r.dados);
      });
      return undefined;
    });
  }

  /** Recalcula BASE64URL(SHA-256(code_verifier)) no navegador e compara com o code_challenge. */
  protected async conferirS256(): Promise<void> {
    const inicio = this.inicio();
    if (!inicio) return;
    this.s256Confere.set((await desafioS256(inicio.codeVerifier)) === inicio.codeChallenge);
  }

  protected consultar(state: string): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.consultar(state));
      this.resultado.set(r.dados);
      this.linhaTempo.set(r.chamadas);
      if (r.dados.situacao === 'CONCLUIDO' && r.dados.tokens) {
        this.tokensLab.guardar({
          origem: `Authorization Code (${r.dados.client})`,
          client: r.dados.client,
          usuario: r.dados.usuario,
          tokens: r.dados.tokens,
        });
      }
    });
  }

  protected repetir(): void {
    const state = this.resultado()?.state;
    if (!state) return;
    this.erro.set(null);
    this.aviso.set(null);
    this.api.repetir(state).subscribe({
      next: () => this.consultar(state),
      error: (e) => {
        this.aviso.set(`Recusado, como esperado: ${mensagemDeErro(e)}. O code é de uso único.`);
        this.recarregarSemLimpar(state);
      },
    });
  }

  protected adulterarState(): void {
    const state = this.resultado()?.state ?? this.inicio()?.state ?? 'state-qualquer';
    const adulterado = state.slice(0, -2) + (state.endsWith('xx') ? 'yy' : 'xx');
    this.erro.set(null);
    this.aviso.set(null);
    this.api.callbackAdulterado(adulterado).subscribe({
      next: () =>
        this.erro.set('O backend aceitou um state adulterado — isso não deveria acontecer.'),
      error: (e) =>
        this.aviso.set(
          `Recusado, como esperado: ${mensagemDeErro(e)} (state enviado: ${adulterado}).`,
        ),
    });
  }

  private recarregarSemLimpar(state: string): void {
    this.api.consultar(state).subscribe({
      next: (r) => {
        this.resultado.set(r.dados);
        this.linhaTempo.set(r.chamadas);
      },
    });
  }

  protected analisar(): void {
    void this.router.navigate(['/tokens']);
  }

  protected novoLogin(): void {
    this.resultado.set(null);
    this.linhaTempo.set([]);
    this.inicio.set(null);
    void this.router.navigate(['/fluxo-codigo']);
  }
}
