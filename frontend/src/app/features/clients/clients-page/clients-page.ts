import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { firstValueFrom, map } from 'rxjs';
import { Cliente, Segredo } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { mascarar } from '../../../core/util/formatos';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { SistemaApi } from '../../inicio/sistema-api';
import { ClientsApi } from '../clients-api';

interface LinhaComparacao {
  rotulo: string;
  a: string;
  b: string;
}

const SIM_NAO = (valor: boolean) => (valor ? 'sim' : 'não');

@Component({
  selector: 'app-clients-page',
  imports: [PaginaCabecalho, TabelaEndpoints, BotaoCopiar, RouterLink],
  templateUrl: './clients-page.html',
  styleUrl: './clients-page.scss',
  host: { class: 'pagina', 'data-tipo': 'realm' },
})
export class ClientsPage {
  private readonly api = inject(ClientsApi);
  private readonly sistema = inject(SistemaApi);

  protected readonly clients = signal<Cliente[] | null>(null);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly idA = signal('lab-spa');
  protected readonly idB = signal('lab-bff');
  // A lista não traz os escopos (custariam duas chamadas por client): a comparação busca o detalhe dos dois.
  private readonly detalheA = rxResource({
    params: () => this.idA(),
    stream: ({ params }) => this.api.buscar(params).pipe(map((r) => r.dados)),
  });
  private readonly detalheB = rxResource({
    params: () => this.idB(),
    stream: ({ params }) => this.api.buscar(params).pipe(map((r) => r.dados)),
  });
  protected readonly clienteA = computed(() =>
    this.detalheA.hasValue() ? this.detalheA.value() : null,
  );
  protected readonly clienteB = computed(() =>
    this.detalheB.hasValue() ? this.detalheB.value() : null,
  );
  protected readonly erroComparacao = computed(() => {
    const erro = this.detalheA.error() ?? this.detalheB.error();
    return erro ? mensagemDeErro(erro) : null;
  });

  protected readonly confidenciais = computed(() =>
    (this.clients() ?? []).filter((c) => !c.publico),
  );
  protected readonly idSegredo = signal('lab-bff');
  protected readonly segredo = signal<Segredo | null>(null);
  protected readonly segredoVisivel = signal(false);
  protected readonly mascarar = mascarar;

  protected readonly idRedirect = signal('lab-bff');
  protected readonly clienteRedirect = computed(
    () => this.clients()?.find((c) => c.clientId === this.idRedirect()) ?? null,
  );
  protected readonly textoRedirects = signal('');

  protected readonly comparacao = computed<LinhaComparacao[]>(() => {
    const a = this.clienteA();
    const b = this.clienteB();
    if (!a || !b) return [];
    const linha = (rotulo: string, f: (c: Cliente) => string): LinhaComparacao => ({
      rotulo,
      a: f(a),
      b: f(b),
    });
    const lista = (valores: string[] | null) => (valores?.length ? valores.join('\n') : '—');
    return [
      linha('Tipo', (c) => (c.publico ? 'público (sem segredo)' : 'confidencial (com segredo)')),
      linha('Authorization Code (standard flow)', (c) => SIM_NAO(c.fluxoPadrao)),
      linha('PKCE exigido', (c) => c.pkce ?? 'não exigido'),
      linha('Senha direta (ROPC)', (c) => SIM_NAO(c.fluxoDireto)),
      linha('Client credentials (conta de serviço)', (c) => SIM_NAO(c.contasServico)),
      linha('Device grant', (c) => SIM_NAO(c.dispositivo)),
      linha('Token exchange', (c) => SIM_NAO(c.tokenExchange)),
      linha('Redirect URIs', (c) => lista(c.redirectUris)),
      linha('Web origins (CORS)', (c) => lista(c.webOrigins)),
      linha('Post logout redirect', (c) => lista(c.postLogoutRedirectUris)),
      linha('Backchannel logout URL', (c) => c.backchannelLogoutUrl ?? '—'),
      linha('Escopos padrão', (c) => lista(c.escoposPadrao)),
      linha('Escopos opcionais', (c) => lista(c.escoposOpcionais)),
    ];
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /admin/realms/lab/clients',
      cli: 'kcadm.sh get clients -r lab',
      descricao: 'Lista os clients (o lab filtra os lab-*).',
    },
    {
      endpoint: 'GET /admin/realms/lab/clients?clientId=lab-bff',
      cli: 'kcadm.sh get clients -r lab -q clientId=lab-bff',
      descricao: 'Acha o id interno (UUID) a partir do clientId.',
    },
    {
      endpoint: 'GET …/clients/{id}/default-client-scopes',
      cli: 'kcadm.sh get clients/{id}/default-client-scopes -r lab',
      descricao: 'Escopos sempre incluídos no token.',
    },
    {
      endpoint: 'PUT /admin/realms/lab/clients/{id}',
      cli: "kcadm.sh update clients/{id} -r lab -s 'redirectUris=[…]'",
      descricao: 'Atualiza a representação inteira do client.',
    },
    {
      endpoint: 'GET …/clients/{id}/client-secret',
      cli: 'kcadm.sh get clients/{id}/client-secret -r lab',
      descricao: 'Lê o segredo (só client confidencial).',
    },
    {
      endpoint: 'POST …/clients/{id}/client-secret',
      cli: 'kcadm.sh create clients/{id}/client-secret -r lab',
      descricao: 'Gera um segredo novo: o antigo para de valer na hora.',
    },
  ];

  constructor() {
    this.carregar();
    this.lerSegredo();
  }

  protected carregar(): void {
    this.api.listar().subscribe({
      next: (r) => {
        this.clients.set(r.dados);
        this.sincronizarRedirects();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected escolher(lado: 'A' | 'B' | 'segredo' | 'redirect', evento: Event): void {
    const valor = (evento.target as HTMLSelectElement).value;
    if (lado === 'A') this.idA.set(valor);
    else if (lado === 'B') this.idB.set(valor);
    else if (lado === 'segredo') {
      this.idSegredo.set(valor);
      this.lerSegredo();
    } else {
      this.idRedirect.set(valor);
      this.sincronizarRedirects();
    }
  }

  protected editarRedirects(evento: Event): void {
    this.textoRedirects.set((evento.target as HTMLTextAreaElement).value);
  }

  private sincronizarRedirects(): void {
    this.textoRedirects.set((this.clienteRedirect()?.redirectUris ?? []).join('\n'));
  }

  private recarregarComparacao(): void {
    this.detalheA.reload();
    this.detalheB.reload();
  }

  private atualizarCliente(cliente: Cliente): void {
    this.clients.update((lista) =>
      (lista ?? []).map((c) => (c.clientId === cliente.clientId ? cliente : c)),
    );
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

  protected lerSegredo(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.segredo(this.idSegredo()));
      this.segredo.set(r.dados);
    });
  }

  protected rotacionar(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.rotacionar(this.idSegredo()));
      this.segredo.set(r.dados);
      this.aviso.set(
        `Segredo do ${r.dados.clientId} rotacionado. O backend continua usando o segredo fixo do lab: a próxima troca de code com ${r.dados.clientId} vai falhar com unauthorized_client.`,
      );
    });
  }

  protected restaurar(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.restaurar(this.idSegredo()));
      this.segredo.set(r.dados);
      this.aviso.set(`Segredo do ${r.dados.clientId} voltou ao valor fixo do lab.`);
    });
  }

  protected salvarRedirects(): void {
    const uris = this.textoRedirects()
      .split('\n')
      .map((u) => u.trim())
      .filter(Boolean);
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.redirectUris(this.idRedirect(), uris));
      this.atualizarCliente(r.dados);
      this.sincronizarRedirects();
      this.recarregarComparacao();
      this.aviso.set(
        uris.length
          ? `Redirect URIs de ${r.dados.clientId} atualizados.`
          : `${r.dados.clientId} ficou sem redirect URI: o login vai parar na tela de erro do Keycloak (Invalid parameter: redirect_uri).`,
      );
    });
  }

  protected restaurarTudo(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.sistema.preparar());
      const atualizados = r.dados.passos.filter((p) => p.situacao === 'ATUALIZADO').length;
      this.carregar();
      this.lerSegredo();
      this.recarregarComparacao();
      this.aviso.set(
        `Preparar corrigiu ${atualizados} ${atualizados === 1 ? 'objeto' : 'objetos'} de volta ao padrão do lab.`,
      );
    });
  }
}
