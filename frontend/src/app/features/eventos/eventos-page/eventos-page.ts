import { KeyValuePipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { EventoAdmin, EventoLogin, LogoutRecebido, Sessao } from '../../../core/api/modelos';
import { TerminalStore } from '../../../core/terminal/terminal-store';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarData } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { VisorJson } from '../../../shared/ui/visor-json/visor-json';
import { EventosApi, URL_FLUXO_BACKCHANNEL } from '../eventos-api';

type EstadoSse = 'conectando' | 'conectado' | 'reconectando' | 'indisponivel';

const TIPOS_LOGIN = [
  '',
  'LOGIN',
  'LOGIN_ERROR',
  'LOGOUT',
  'CODE_TO_TOKEN',
  'CODE_TO_TOKEN_ERROR',
  'REFRESH_TOKEN',
  'CLIENT_LOGIN',
  'TOKEN_EXCHANGE',
  'INTROSPECT_TOKEN',
  'USER_INFO_REQUEST',
  'SEND_RESET_PASSWORD',
  'UPDATE_PASSWORD',
  'UPDATE_TOTP',
];

@Component({
  selector: 'app-eventos-page',
  imports: [PaginaCabecalho, TabelaEndpoints, VisorJson, RouterLink, KeyValuePipe],
  templateUrl: './eventos-page.html',
  styleUrl: './eventos-page.scss',
  host: { class: 'pagina', 'data-tipo': 'evento' },
})
export class EventosPage {
  private readonly api = inject(EventosApi);
  private readonly terminal = inject(TerminalStore);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly tiposLogin = TIPOS_LOGIN;
  protected readonly formatarData = formatarData;

  protected readonly sessoes = signal<Sessao[] | null>(null);
  protected readonly recebidos = signal<LogoutRecebido[]>([]);
  protected readonly estadoSse = signal<EstadoSse>('conectando');
  protected readonly eventosLogin = signal<EventoLogin[] | null>(null);
  protected readonly eventosAdmin = signal<EventoAdmin[] | null>(null);
  protected readonly tipoLogin = signal('');
  protected readonly usuarioLogin = signal('');

  protected readonly usuariosComSessao = computed(() => [
    ...new Set((this.sessoes() ?? []).map((s) => s.usuario)),
  ]);

  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /admin/realms/lab/clients/{id}/user-sessions',
      cli: 'kcadm.sh get clients/{id}/user-sessions -r lab',
      descricao: 'Sessões SSO que passaram por um client.',
    },
    {
      endpoint: 'DELETE /admin/realms/lab/sessions/{id}',
      cli: 'kcadm.sh delete sessions/{id} -r lab',
      descricao: 'Derruba uma sessão. O Keycloak avisa os clients com backchannel logout.',
    },
    {
      endpoint: 'POST …/users/{id}/logout',
      cli: 'kcadm.sh create users/{id}/logout -r lab -n',
      descricao: 'Encerra todas as sessões do usuário.',
    },
    {
      endpoint: 'POST /v1/fluxos/backchannel-logout',
      cli: '(chamado pelo Keycloak) logout_token=eyJ…',
      descricao: 'O Keycloak avisa o backend, por trás do navegador, que a sessão acabou.',
    },
    {
      endpoint: 'GET /admin/realms/lab/events?type=LOGIN',
      cli: 'kcadm.sh get events -r lab -q type=LOGIN',
      descricao: 'Eventos de usuário: logins, erros, trocas de code, renovações.',
    },
    {
      endpoint: 'GET /admin/realms/lab/admin-events',
      cli: 'kcadm.sh get admin-events -r lab',
      descricao: 'Tudo o que foi mudado pela Admin API, com autor e representação.',
    },
  ];

  constructor() {
    this.carregarSessoes();
    this.carregarLogin();
    this.carregarAdmin();
    this.api.backchannel().subscribe({
      next: (r) => this.recebidos.set([...r.dados].reverse()),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.conectarSse();
  }

  /** O fluxo SSE do backend: cada logout_token que o Keycloak manda aparece aqui na hora. */
  private conectarSse(): void {
    if (typeof EventSource === 'undefined') {
      this.estadoSse.set('indisponivel');
      return;
    }
    const fonte = new EventSource(URL_FLUXO_BACKCHANNEL);
    fonte.onopen = () => this.estadoSse.set('conectado');
    fonte.onerror = () => this.estadoSse.set('reconectando');
    fonte.onmessage = (mensagem: MessageEvent<string>) => {
      try {
        const evento = JSON.parse(mensagem.data) as LogoutRecebido;
        this.recebidos.update((lista) =>
          [evento, ...lista.filter((e) => e.id !== evento.id)].slice(0, 50),
        );
        this.terminal.registrar({
          metodo: 'SSE',
          url: URL_FLUXO_BACKCHANNEL,
          status: 200,
          chamadas: evento.chamada ? [evento.chamada] : [],
          duracaoMs: null,
          erro: null,
        });
        this.carregarSessoes();
      } catch {
        // mensagem que não é um LogoutRecebido (ex.: comentário de keep-alive)
      }
    };
    this.destroyRef.onDestroy(() => fonte.close());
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

  protected valor(evento: Event): string {
    return (evento.target as HTMLInputElement | HTMLSelectElement).value.trim();
  }

  protected carregarSessoes(): void {
    this.api.sessoes().subscribe({
      next: (r) => this.sessoes.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected carregarLogin(evento?: Event): void {
    evento?.preventDefault();
    this.api.login(this.tipoLogin(), this.usuarioLogin()).subscribe({
      next: (r) => this.eventosLogin.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected carregarAdmin(): void {
    this.api.admin().subscribe({
      next: (r) => this.eventosAdmin.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected derrubar(sessao: Sessao): void {
    void this.executar(async () => {
      await firstValueFrom(this.api.encerrarSessao(sessao.id));
      this.sessoes.update((lista) => (lista ?? []).filter((s) => s.id !== sessao.id));
      this.aviso.set(
        sessao.clients.includes('lab-bff')
          ? `Sessão de ${sessao.usuario} derrubada. Ela passou pelo lab-bff: o backchannel logout deve chegar abaixo em instantes.`
          : `Sessão de ${sessao.usuario} derrubada. Ela não passou pelo lab-bff, então nenhum backchannel é enviado ao backend.`,
      );
    });
  }

  protected logoutGeral(usuario: string): void {
    void this.executar(async () => {
      await firstValueFrom(this.api.logoutUsuario(usuario));
      this.carregarSessoes();
      this.aviso.set(`Todas as sessões de ${usuario} foram encerradas.`);
    });
  }

  protected limparRecebidos(): void {
    void this.executar(async () => {
      await firstValueFrom(this.api.limparBackchannel());
      this.recebidos.set([]);
    });
  }

  protected representacao(evento: EventoAdmin): unknown {
    if (!evento.representacao) return null;
    try {
      return JSON.parse(evento.representacao);
    } catch {
      return evento.representacao;
    }
  }
}
