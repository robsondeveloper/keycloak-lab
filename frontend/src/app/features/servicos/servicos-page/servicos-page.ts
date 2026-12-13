import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import {
  Audiencia,
  ChamadaApi,
  RecursoProtegido,
  TokenServico,
  TokenTrocado,
} from '../../../core/api/modelos';
import { TokensLab } from '../../../core/tokens/tokens-lab';
import { mensagemDeErro } from '../../../core/util/erros';
import { faixaStatus } from '../../../core/util/formatos';
import { payloadJwt } from '../../../core/util/jwt';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { TabelaClaims } from '../../../shared/ui/tabela-claims/tabela-claims';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { VisorJson } from '../../../shared/ui/visor-json/visor-json';
import { VisorJwt } from '../../../shared/ui/visor-jwt/visor-jwt';
import { ServicosApi } from '../servicos-api';

type OrigemToken = 'nenhum' | 'servico' | 'login' | 'trocado';

interface Operacao {
  chave: string;
  metodo: 'GET' | 'POST';
  recurso: RecursoProtegido;
  papeis: string;
}

interface LinhaMatriz {
  origem: OrigemToken;
  rotulo: string;
  detalhe: string;
  token: string | null;
  disponivel: boolean;
}

interface Celula {
  chamada: ChamadaApi;
  origem: OrigemToken;
}

const OPERACOES: Operacao[] = [
  { chave: 'GET eu', metodo: 'GET', recurso: 'eu', papeis: 'qualquer token válido' },
  {
    chave: 'GET pedidos',
    metodo: 'GET',
    recurso: 'pedidos',
    papeis: 'cliente, vendedor, gerente ou pedidos:ler',
  },
  {
    chave: 'POST pedidos',
    metodo: 'POST',
    recurso: 'pedidos',
    papeis: 'vendedor (ou gerente) ou pedidos:escrever',
  },
  {
    chave: 'GET relatorios',
    metodo: 'GET',
    recurso: 'relatorios',
    papeis: 'gerente ou relatorios:ver',
  },
];

const SIGNIFICADO: Record<string, string> = {
  ok: 'aceito',
  negado401: '401: não sei quem é você',
  negado403: '403: sei quem é, mas não pode',
};

@Component({
  selector: 'app-servicos-page',
  imports: [PaginaCabecalho, TabelaEndpoints, TabelaClaims, VisorJwt, VisorJson, RouterLink],
  templateUrl: './servicos-page.html',
  styleUrl: './servicos-page.scss',
  host: { class: 'pagina', 'data-tipo': 'servico' },
})
export class ServicosPage {
  private readonly api = inject(ServicosApi);
  protected readonly tokensLab = inject(TokensLab);

  protected readonly operacoes = OPERACOES;
  protected readonly faixaStatus = faixaStatus;

  protected readonly tokenServico = signal<TokenServico | null>(null);
  protected readonly trocado = signal<TokenTrocado | null>(null);
  protected readonly audiencia = signal<Audiencia | null>(null);
  protected readonly celulas = signal<Record<string, Celula>>({});
  protected readonly selecionada = signal<string | null>(null);
  protected readonly celulaSelecionada = computed(() => {
    const chave = this.selecionada();
    return chave ? (this.celulas()[chave] ?? null) : null;
  });

  protected readonly origemTroca = signal<'login' | 'servico'>('login');
  protected readonly audienciaTroca = signal('lab-api');

  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly linhas = computed<LinhaMatriz[]>(() => {
    const servico = this.tokenServico();
    const guardado = this.tokensLab.atual();
    const trocado = this.trocado();
    const audLogin = payloadJwt(guardado?.tokens.accessToken)?.['aud'];
    return [
      {
        origem: 'nenhum',
        rotulo: 'Sem token',
        detalhe: 'nenhum Authorization',
        token: null,
        disponivel: true,
      },
      {
        origem: 'servico',
        rotulo: 'Token do serviço',
        detalhe: servico
          ? `lab-servico · ${servico.papeisApi.join(', ') || 'sem papéis'}`
          : 'obtenha acima',
        token: servico?.accessToken ?? null,
        disponivel: !!servico,
      },
      {
        origem: 'login',
        rotulo: 'Token do último login',
        detalhe: guardado
          ? `${guardado.usuario ?? '?'} via ${guardado.client} · aud ${JSON.stringify(audLogin ?? '—')}`
          : 'faça login no módulo 3',
        token: guardado?.tokens.accessToken ?? null,
        disponivel: !!guardado?.tokens.accessToken,
      },
      {
        origem: 'trocado',
        rotulo: 'Token trocado',
        detalhe: trocado
          ? `aud ${JSON.stringify(trocado.audiencia)} · azp ${trocado.emitidoPara ?? '—'}`
          : 'faça a troca abaixo',
        token: trocado?.accessToken ?? null,
        disponivel: !!trocado,
      },
    ];
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST …/openid-connect/token (client_credentials)',
      cli: 'curl -d grant_type=client_credentials -d client_id=lab-servico -d client_secret=… …/token',
      descricao: 'Token da própria aplicação, sem usuário: a conta de serviço do client.',
    },
    {
      endpoint: 'GET /v1/protegido/pedidos',
      cli: 'curl -H "Authorization: Bearer eyJ…" http://localhost:28280/v1/protegido/pedidos',
      descricao: 'API da loja protegida pelo quarkus-oidc (valida assinatura, iss, aud e papéis).',
    },
    {
      endpoint: 'DELETE …/client-scopes/{id}/protocol-mappers/models/{mapper}',
      cli: 'kcadm.sh delete client-scopes/{id}/protocol-mappers/models/{mapper} -r lab',
      descricao: 'Remove o audience mapper: lab-api sai do aud dos próximos tokens.',
    },
    {
      endpoint: 'POST …/openid-connect/token (token-exchange)',
      cli: 'curl -d grant_type=urn:ietf:params:oauth:grant-type:token-exchange -d subject_token=eyJ… -d audience=lab-api -d client_id=lab-bff -d client_secret=… …/token',
      descricao: 'Standard Token Exchange (RFC 8693): troca um token por outro mais restrito.',
    },
  ];

  constructor() {
    this.api.audiencia().subscribe({
      next: (r) => this.audiencia.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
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

  protected obterToken(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.token());
      this.tokenServico.set(r.dados);
      this.limparLinha('servico');
    });
  }

  private limparLinha(origem: OrigemToken): void {
    this.celulas.update((atual) =>
      Object.fromEntries(Object.entries(atual).filter(([, c]) => c.origem !== origem)),
    );
  }

  protected chave(origem: OrigemToken, op: Operacao): string {
    return `${origem}|${op.chave}`;
  }

  protected chamar(linha: LinhaMatriz, op: Operacao): void {
    const chave = this.chave(linha.origem, op);
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.chamar(op.metodo, op.recurso, linha.token));
      this.celulas.update((atual) => ({
        ...atual,
        [chave]: { chamada: r.dados, origem: linha.origem },
      }));
      this.selecionada.set(chave);
    });
  }

  protected significado(status: number): string {
    if (status >= 200 && status < 300) return SIGNIFICADO['ok'];
    if (status === 401) return SIGNIFICADO['negado401'];
    if (status === 403) return SIGNIFICADO['negado403'];
    return `HTTP ${status}`;
  }

  protected alternarAudiencia(): void {
    const atual = this.audiencia();
    if (!atual) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.ligarAudiencia(!atual.ligada));
      this.audiencia.set(r.dados);
      this.aviso.set(
        r.dados.ligada
          ? 'Audience mapper de volta: os próximos tokens trazem lab-api no aud.'
          : 'Audience mapper removido. Tokens já emitidos continuam com aud; obtenha um token novo do serviço e chame a API: 401.',
      );
    });
  }

  protected escolherOrigemTroca(evento: Event): void {
    this.origemTroca.set((evento.target as HTMLSelectElement).value as 'login' | 'servico');
  }

  protected editarAudienciaTroca(evento: Event): void {
    this.audienciaTroca.set((evento.target as HTMLInputElement).value.trim());
  }

  protected trocar(): void {
    const subject =
      this.origemTroca() === 'login'
        ? this.tokensLab.accessToken()
        : (this.tokenServico()?.accessToken ?? null);
    if (!subject) {
      this.erro.set(
        this.origemTroca() === 'login'
          ? 'Sem token de login: faça login com lab-bff no módulo 3.'
          : 'Obtenha antes o token do serviço.',
      );
      return;
    }
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.trocar(subject, this.audienciaTroca() || 'lab-api'));
      this.trocado.set(r.dados);
      this.limparLinha('trocado');
      this.aviso.set(
        'Token trocado: veja aud e azp do novo token e use-o na matriz (linha “Token trocado”).',
      );
    });
  }
}
