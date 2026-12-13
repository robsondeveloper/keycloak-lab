import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import {
  AnatomiaToken,
  Claims,
  ClienteComRefresh,
  Introspeccao,
  RespostaHttp,
  TipoTokenRevogado,
} from '../../../core/api/modelos';
import { TokensLab } from '../../../core/tokens/tokens-lab';
import { mensagemDeErro } from '../../../core/util/erros';
import { faixaStatus, formatarData, formatarSegundos } from '../../../core/util/formatos';
import { adulterarJwt, payloadJwt } from '../../../core/util/jwt';
import { criarRelogio, segundosAte } from '../../../core/util/relogio';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { TabelaClaims } from '../../../shared/ui/tabela-claims/tabela-claims';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { VisorJson } from '../../../shared/ui/visor-json/visor-json';
import { VisorJwt } from '../../../shared/ui/visor-jwt/visor-jwt';
import { TokensApi } from '../tokens-api';

type TipoGuardado = 'access' | 'id' | 'refresh';

interface Renovacao {
  linhas: { nome: string; antes: string; depois: string }[];
}

const CLAIMS_RENOVACAO = ['iat', 'exp', 'jti', 'sid', 'auth_time'];

@Component({
  selector: 'app-tokens-page',
  imports: [PaginaCabecalho, TabelaEndpoints, TabelaClaims, VisorJwt, VisorJson, RouterLink],
  templateUrl: './tokens-page.html',
  styleUrl: './tokens-page.scss',
  host: { class: 'pagina', 'data-tipo': 'token' },
})
export class TokensPage {
  private readonly api = inject(TokensApi);
  protected readonly tokensLab = inject(TokensLab);
  private readonly agora = criarRelogio();

  protected readonly faixaStatus = faixaStatus;
  protected readonly formatarData = formatarData;

  protected readonly token = signal('');
  protected readonly origemToken = signal<string | null>(null);
  protected readonly adulterado = signal(false);

  protected readonly anatomia = signal<AnatomiaToken | null>(null);
  protected readonly introspeccao = signal<Introspeccao | null>(null);
  protected readonly userinfo = signal<RespostaHttp | null>(null);
  protected readonly renovacao = signal<Renovacao | null>(null);
  protected readonly urlLogout = signal<string | null>(null);
  protected readonly tipoRevogacao = signal<TipoTokenRevogado>('access_token');

  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly restante = computed(() => {
    const a = this.anatomia();
    if (!a?.expiraEm) return null;
    return segundosAte(a.expiraEm, this.agora());
  });
  protected readonly restanteTexto = computed(() => {
    const r = this.restante();
    return r === null ? '—' : r === 0 ? 'expirado' : formatarSegundos(r);
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /realms/lab/protocol/openid-connect/certs',
      cli: 'curl -s http://localhost:28400/realms/lab/protocol/openid-connect/certs',
      descricao:
        'JWKS: as chaves públicas do realm. A API acha a chave pelo kid e confere a assinatura offline.',
    },
    {
      endpoint: 'POST …/openid-connect/token/introspect',
      cli: 'curl -u lab-api:… -d token=eyJ… …/token/introspect',
      descricao:
        'Pergunta ao Keycloak se o token ainda vale (vê revogação e logout). Exige client autenticado.',
    },
    {
      endpoint: 'GET …/openid-connect/userinfo',
      cli: 'curl -H "Authorization: Bearer eyJ…" …/userinfo',
      descricao: 'Claims do usuário, a partir de um access token com escopo openid.',
    },
    {
      endpoint: 'POST …/openid-connect/token (refresh_token)',
      cli: 'curl -d grant_type=refresh_token -d refresh_token=eyJ… -d client_id=lab-spa …/token',
      descricao:
        'Novo access token sem pedir a senha. Só o client que recebeu o refresh pode usá-lo.',
    },
    {
      endpoint: 'POST …/openid-connect/revoke',
      cli: 'curl -d token=eyJ… -d token_type_hint=access_token -d client_id=lab-spa …/revoke',
      descricao: 'Revoga um token (RFC 7009).',
    },
    {
      endpoint: 'GET …/openid-connect/logout',
      cli: 'http://localhost:28400/realms/lab/protocol/openid-connect/logout?id_token_hint=eyJ…',
      descricao:
        'Logout iniciado pela aplicação: encerra a sessão SSO e volta ao post_logout_redirect_uri.',
    },
  ];

  constructor() {
    if (this.tokensLab.atual()?.tokens.accessToken) {
      this.usarGuardado('access');
    }
  }

  protected usarGuardado(tipo: TipoGuardado): void {
    const g = this.tokensLab.atual();
    const valor =
      tipo === 'access'
        ? g?.tokens.accessToken
        : tipo === 'id'
          ? g?.tokens.idToken
          : g?.tokens.refreshToken;
    if (!g || !valor) return;
    this.token.set(valor);
    this.adulterado.set(false);
    this.origemToken.set(
      `${tipo === 'access' ? 'access' : tipo === 'id' ? 'ID' : 'refresh'} token · ${g.origem}`,
    );
    this.limparResultados();
    this.decodificar();
  }

  protected colar(evento: Event): void {
    this.token.set((evento.target as HTMLTextAreaElement).value.trim());
    this.origemToken.set('colado');
    this.adulterado.set(false);
    this.limparResultados();
  }

  private limparResultados(): void {
    this.anatomia.set(null);
    this.introspeccao.set(null);
    this.userinfo.set(null);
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

  protected decodificar(): void {
    const token = this.token();
    if (!token) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.decodificar(token));
      this.anatomia.set(r.dados);
    });
  }

  protected adulterar(): void {
    const novo = adulterarJwt(this.token());
    if (!novo) {
      this.erro.set('Não consegui decodificar o payload deste token para adulterar.');
      return;
    }
    this.token.set(novo);
    this.adulterado.set(true);
    this.origemToken.set(
      'adulterado: preferred_username=mallory e papel gerente, assinatura original',
    );
    this.limparResultados();
    this.decodificar();
  }

  protected introspectar(): void {
    const token = this.token();
    if (!token) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.introspectar(token));
      this.introspeccao.set(r.dados);
    });
  }

  protected consultarUserinfo(): void {
    const token = this.token();
    if (!token) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.userinfo(token));
      this.userinfo.set(r.dados);
    });
  }

  protected renovar(): void {
    const g = this.tokensLab.atual();
    if (!g?.tokens.refreshToken) return;
    const antes = payloadJwt(g.tokens.accessToken);
    void this.executar(async () => {
      const r = await firstValueFrom(
        this.api.renovar(g.tokens.refreshToken ?? '', g.client as ClienteComRefresh),
      );
      const depois: Claims = r.dados.claimsAccess ?? payloadJwt(r.dados.tokens.accessToken) ?? {};
      const texto = (c: Claims | null, nome: string) => {
        const v = c?.[nome];
        if (v === undefined) return '—';
        return typeof v === 'number' && (nome === 'iat' || nome === 'exp' || nome === 'auth_time')
          ? formatarData(v)
          : String(v);
      };
      this.renovacao.set({
        linhas: CLAIMS_RENOVACAO.map((nome) => ({
          nome,
          antes: texto(antes, nome),
          depois: texto(depois, nome),
        })),
      });
      this.tokensLab.guardar({ ...g, origem: `renovação (${g.client})`, tokens: r.dados.tokens });
      this.usarGuardado('access');
      this.aviso.set(
        'Tokens renovados: novo iat/exp e novo jti, mesma sessão (sid) e mesmo auth_time.',
      );
    });
  }

  protected escolherRevogacao(evento: Event): void {
    this.tipoRevogacao.set((evento.target as HTMLSelectElement).value as TipoTokenRevogado);
  }

  protected revogar(): void {
    const g = this.tokensLab.atual();
    const tipo = this.tipoRevogacao();
    const valor = tipo === 'access_token' ? g?.tokens.accessToken : g?.tokens.refreshToken;
    if (!g || !valor) return;
    void this.executar(async () => {
      await firstValueFrom(this.api.revogar(valor, tipo, g.client as ClienteComRefresh));
      this.token.set(valor);
      this.origemToken.set(`${tipo} revogado · ${g.origem}`);
      this.adulterado.set(false);
      this.limparResultados();
      const r = await firstValueFrom(this.api.introspectar(valor));
      this.introspeccao.set(r.dados);
      const d = await firstValueFrom(this.api.decodificar(valor));
      this.anatomia.set(d.dados);
      this.aviso.set(
        `${tipo} revogado. A assinatura continua válida (nada mudou no JWT), mas a introspecção agora diz active: ${r.dados.ativo}.`,
      );
    });
  }

  protected montarLogout(): void {
    const idToken = this.tokensLab.atual()?.tokens.idToken;
    if (!idToken) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.logout(idToken));
      this.urlLogout.set(r.dados.url);
    });
  }
}
